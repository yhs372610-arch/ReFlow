# 정해진 역할대로 월별 값을 읽고, 저장해도 되는지 검사한다.
import datetime
import re
import statistics
from dataclasses import dataclass, field

from openpyxl.utils import column_index_from_string, get_column_letter

from import_rules import find_waste_type, parse_month_header
from import_table import is_empty, is_number, to_number

KINDS = ["GENERAL", "FOOD", "RECYCLABLE"]
TON_PER_UNIT = {"TON": 1, "KG": 0.001}
TOTAL_ROW = re.compile(r"합\s*계|소\s*계|총\s*계|계|누\s*계|(월\s*)?평\s*균")


@dataclass
class Problem:
    code: str
    blocks: bool        # True면 고치기 전에는 저장할 수 없음, False면 사람이 확인
    message: str
    cells: list = field(default_factory=list)


@dataclass
class Result:
    values: list = field(default_factory=list)   # {"month", "waste_type", "amount_ton", "source_cell"}
    problems: list = field(default_factory=list)

    @property
    def blocked(self):
        return any(p.blocks for p in self.problems)

    def add(self, code, blocks, message, cells=()):
        self.problems.append(Problem(code, blocks, message, list(cells)))


def parse_year(value):
    """(연도, 월). 월이 없으면 (연도, None), 읽을 수 없으면 None"""
    if isinstance(value, datetime.date):
        return value.year, value.month
    if isinstance(value, float):
        # 엑셀에 숫자로 적힌 2025.1은 1월인지 10월인지 알 수 없다.
        if not value.is_integer():
            return None
        value = int(value)
    text = str(value).strip()
    match = (
        re.fullmatch(r"((?:19|20)\d{2})\s*년?", text)
        or re.fullmatch(r"((?:19|20)\d{2})(\d{2})", text)
        or re.fullmatch(r"((?:19|20)\d{2})\s*[년.\-/]\s*(\d{1,2})\s*월?(?:\s*[.\-/]\s*\d{1,2})?\.?", text)
    )
    if not match:
        return None
    month = int(match[2]) if match.lastindex == 2 else None
    return (int(match[1]), month) if month is None or 1 <= month <= 12 else None


def parse_month(value):
    if isinstance(value, float) and value.is_integer():
        value = int(value)
    match = re.fullmatch(r"(\d{1,2})\s*월?", str(value).strip())
    return int(match[1]) if match and 1 <= int(match[1]) <= 12 else None


def _is_total_row(row, amount_columns):
    return any(
        isinstance(v, str) and TOTAL_ROW.fullmatch(re.sub(r"^\d{4}\s*년?도?\s*", "", v.strip()))
        for c, v in enumerate(row) if c not in amount_columns
    )


def read_values(table, roles, unit=None):
    """숫자는 원본 칸에서만 읽는다. 읽을 수 없는 칸은 건너뛰지 않고 문제로 남긴다."""
    result = Result()
    unit = unit or table.unit
    columns = {}
    for letter, role in roles.items():
        columns.setdefault(role, []).append(column_index_from_string(letter) - 1)

    def first(role):
        return columns.get(role, [None])[0]

    def cell(c, r):
        return f"{table.sheet}!{get_column_letter(c + 1)}{r}"

    if "PLACE" in columns:
        result.add("PARTIAL_DATA", True, "아파트나 동별 자료라 지역 전체 값으로 저장할 수 없습니다.")
        return result
    if any(len(columns.get(role, [])) > 1 for role in ("YEAR", "MONTH", "WASTE_TYPE_NAME", "AMOUNT",
                                                        "AMOUNT_GENERAL", "AMOUNT_FOOD", "AMOUNT_RECYCLABLE")):
        result.add("ROLE_CONFLICT", True, "같은 역할을 고른 열이 두 개 이상입니다.")
        return result

    # 수거량 열마다 (열, 종류, 머리글의 연도, 머리글의 월)
    amounts = [(c, None, *parse_month_header(table.names[c])) for c in columns.get("AMOUNT_OF_ONE_MONTH", [])
               if parse_month_header(table.names[c])]
    by_kind = [(columns[f"AMOUNT_{kind}"][0], kind, None, None) for kind in KINDS if f"AMOUNT_{kind}" in columns]
    single = [(c, None, None, None) for c in columns.get("AMOUNT", [])]
    if sum(map(bool, (amounts, by_kind, single))) != 1 or len(amounts) != len(columns.get("AMOUNT_OF_ONE_MONTH", [])):
        result.add("NO_AMOUNT", True, "수거량이 있는 열을 정할 수 없습니다.")
        return result
    amounts = amounts or by_kind or single

    type_column, year_column, month_column = first("WASTE_TYPE_NAME"), first("YEAR"), first("MONTH")
    if type_column is None and not by_kind:
        result.add("NO_TYPE", True, "폐기물 종류를 알 수 있는 열이 없습니다.")
        return result
    if unit is None:
        result.add("UNIT_UNKNOWN", True, "단위를 찾지 못했습니다. 단위를 골라 주세요.")

    amount_columns = {c for c, *_ in amounts}
    seen, bad = {}, {}
    file_totals, read_totals = {}, {}
    pending = {}

    for r, row in table.rows:
        if _is_total_row(row, amount_columns):
            # 합계 줄은 값으로 읽지 않고, 바로 위까지 읽은 값과 비교하는 데 쓴다.
            for c in amount_columns:
                total = to_number(row[c]) if not is_empty(row[c]) else None
                if total is not None and pending.get(c):
                    file_totals[cell(c, r)] = total
                    read_totals[cell(c, r)] = sum(pending[c])
            pending = {}
            continue
        if all(is_empty(row[c]) for c in amount_columns):
            # 표 아래의 설명 줄이나 아직 값이 없는 달
            continue

        kind_of_row = None
        if type_column is not None:
            kind_of_row = find_waste_type(row[type_column]) if not is_empty(row[type_column]) else None
            if kind_of_row is None:
                bad.setdefault("UNKNOWN_TYPE", []).append(cell(type_column, r))
                continue
            if kind_of_row == "SKIP":
                bad.setdefault("SKIPPED_TYPE", []).append(cell(type_column, r))
                continue

        year_month = parse_year(row[year_column]) if year_column is not None and not is_empty(row[year_column]) else None
        month_of_row = parse_month(row[month_column]) if month_column is not None and not is_empty(row[month_column]) else None

        for c, kind_of_column, header_year, header_month in amounts:
            if is_empty(row[c]):
                continue
            year = header_year or (year_month and year_month[0])
            month = header_month or month_of_row or (year_month and year_month[1])
            if year is None or month is None:
                bad.setdefault("NO_YEAR" if year is None else "NO_MONTH", []).append(cell(c, r))
                continue

            number = to_number(row[c])
            if number is None or number != number or abs(number) == float("inf"):
                bad.setdefault("NOT_NUMBER", []).append(cell(c, r))
                continue
            pending.setdefault(c, []).append(number)
            if number < 0:
                bad.setdefault("NEGATIVE", []).append(cell(c, r))
                continue

            key = (f"{year}-{month:02d}", kind_of_column or kind_of_row)
            if key in seen:
                bad.setdefault("DUPLICATE", []).append(cell(c, r))
                continue
            seen[key] = True
            result.values.append({
                "month": key[0],
                "waste_type": key[1],
                "amount_ton": round(number * TON_PER_UNIT.get(unit, 1), 6),
                "source_cell": cell(c, r),
            })

    messages = {
        "UNKNOWN_TYPE": (True, "모르는 폐기물 종류입니다. 종류를 골라 주세요."),
        "NO_YEAR": (True, "연도를 알 수 없습니다."),
        "NO_MONTH": (True, "월을 알 수 없습니다. 연간 자료는 저장할 수 없습니다."),
        "NOT_NUMBER": (True, "숫자로 읽을 수 없는 칸이 있습니다."),
        "NEGATIVE": (True, "음수가 있습니다."),
        "DUPLICATE": (True, "같은 달과 종류의 값이 두 번 나옵니다. 자동으로 더하지 않습니다."),
        "SKIPPED_TYPE": (False, "저장하지 않는 종류라 읽지 않았습니다."),
    }
    for code, cells in bad.items():
        result.add(code, *messages[code], cells)

    different = [name for name, total in file_totals.items() if abs(total - read_totals[name]) > max(1, abs(total) * 0.001)]
    if different:
        result.add("TOTAL_DIFFERENT", False, "파일의 합계와 읽은 값의 합이 다릅니다.", different)

    unused = [
        c for c, name in enumerate(table.names)
        if roles.get(get_column_letter(c + 1), "OTHER") == "OTHER" and name
        and any(is_number(row[c]) for _, row in table.rows)
    ]
    if unused:
        result.add("UNUSED_NUMBERS", False, "읽지 않은 숫자 열이 있습니다: " + ", ".join(table.names[c] for c in unused))
    if table.other_sheets:
        result.add("OTHER_SHEETS", False, "표가 있는 다른 시트는 읽지 않았습니다: " + ", ".join(table.other_sheets))
    if not result.values and not result.blocked:
        result.add("NO_VALUES", True, "읽은 값이 없습니다.")

    if unit is None:
        # 단위를 모르면 톤으로 오해할 수 있는 값을 돌려주지 않는다.
        result.values = []
    return result


def check_values(result, table, region, file_name, today, stored=None, annual=None):
    """고른 지역, 오늘 날짜, 저장된 값, 연간 통계와 비교한다.

    stored: {("2025-01", "GENERAL"): 톤}, annual: {(2024, "GENERAL"): 톤}
    """
    stored, annual = stored or {}, annual or {}
    named = table.regions
    if named and named != [region]:
        result.add("REGION_MISMATCH", True, f"표에 적힌 지역({', '.join(named)})이 고른 지역({region})과 다릅니다.")
    elif not named:
        result.add("REGION_NOT_FOUND", False, f"표에 지역 이름이 없습니다. 파일명은 {file_name}, 고른 지역은 {region}입니다.")

    future = [v["source_cell"] for v in result.values if v["month"] > f"{today:%Y-%m}"]
    if future:
        result.add("FUTURE_MONTH", True, "아직 오지 않은 달의 값이 있습니다.", future)

    changed = [v["source_cell"] for v in result.values
               if (v["month"], v["waste_type"]) in stored
               and abs(stored[v["month"], v["waste_type"]] - v["amount_ton"]) > 0.0005]
    if changed:
        result.add("STORED_DIFFERENT", True, "이미 저장된 값과 다릅니다.", changed)

    for kind in KINDS:
        items = {v["month"]: v for v in result.values if v["waste_type"] == kind}
        if items:
            _check_one_type(result, kind, items, annual)


def _check_one_type(result, kind, items, annual):
    months = sorted(items)

    year, month = map(int, months[0].split("-"))
    missing = []
    while (current := f"{year}-{month:02d}") < months[-1]:
        if current not in items:
            missing.append(current)
        year, month = (year + 1, 1) if month == 12 else (year, month + 1)
    if missing:
        result.add("MISSING_MONTH", False, f"{kind}: 빠진 달이 있습니다: {', '.join(missing)}")

    zeros = [items[m]["source_cell"] for m in months if items[m]["amount_ton"] == 0]
    if zeros:
        result.add("ZERO", False, f"{kind}: 0인 값이 있습니다. 아직 집계하지 않은 달인지 확인해 주세요.", zeros)

    # 앞뒤 3개월 중앙값과 비교한다.
    unusual = []
    for i, m in enumerate(months):
        near = [items[n]["amount_ton"] for n in months[max(0, i - 3):i] + months[i + 1:i + 4]]
        middle = statistics.median(near) if len(near) >= 3 else 0
        amount = items[m]["amount_ton"]
        if middle > 0 and amount > 0 and not 1 / 1.5 <= amount / middle <= 1.5:
            unusual.append(items[m]["source_cell"])
    if unusual:
        result.add("UNUSUAL", False, f"{kind}: 앞뒤 달과 차이가 큰 값이 있습니다.", unusual)

    # 톤과 kg을 혼동하면 1,000배가 달라진다.
    for year in sorted({m[:4] for m in months}):
        amounts = [items[m]["amount_ton"] for m in months if m[:4] == year]
        reference = annual.get((int(year), kind))
        if len(amounts) == 12 and reference and not 0.1 <= sum(amounts) / reference <= 10:
            result.add("ANNUAL_DIFFERENT", True, f"{kind}: {year}년 합계가 연간 통계와 10배 넘게 차이 납니다. 단위를 확인해 주세요.")
