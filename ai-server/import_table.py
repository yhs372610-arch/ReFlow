# 엑셀·CSV 파일을 열어 열 이름 줄을 찾고, 단위와 지역 이름을 읽는다.
import csv
import datetime
import io
import re
import zipfile
from dataclasses import dataclass, field

from openpyxl import load_workbook
from openpyxl.utils import get_column_letter

MAX_FILE_BYTES = 2 * 1024 * 1024
MAX_UNZIPPED_BYTES = 50 * 1024 * 1024
MAX_CELLS = 200_000

REGIONS = [
    "해운대구", "부산진구", "강서구", "금정구", "기장군", "동래구", "사상구", "사하구", "수영구",
    "연제구", "영도구", "김해시", "남구", "동구", "북구", "서구", "중구",
]
OTHER_PROVINCE = r"(?:서울|대구|인천|광주|대전|울산)(?:특별시|광역시|시)?\s*"
REGION_PATTERN = re.compile(rf"({OTHER_PROVINCE})?(?:부산(?:광역시|시)?)?\s*(?<![가-힣])({'|'.join(REGIONS)})")
REGION_AFTER_BUSAN = re.compile(rf"부산(?:광역시|시)?({'|'.join(REGIONS)})")

# "천톤", "톤/일", "kg/인"은 그대로 읽으면 값이 달라지므로 단위로 인정하지 않는다.
UNIT_PATTERN = re.compile(r"(?<![천백만가-힣A-Za-z])(톤|ton|t|kg|㎏|킬로그램)(?![A-Za-z가-힣])(?!\s*/)", re.IGNORECASE)


class ImportFileError(ValueError):
    """열 수 없거나 받지 않는 파일"""


@dataclass
class Sheet:
    name: str
    rows: list
    merges: list = field(default_factory=list)  # (첫 줄, 첫 열, 끝 줄, 끝 열), 0부터


@dataclass
class Table:
    sheet: str
    header_row: int          # 화면에 보이는 줄 번호(1부터)
    names: list              # 열 이름
    rows: list               # (줄 번호, 값 목록)
    unit: str | None         # TON, KG 또는 찾지 못하면 None
    regions: list
    other_sheets: list


def is_number(value):
    if isinstance(value, bool):
        return False
    if isinstance(value, (int, float)):
        return True
    return isinstance(value, str) and re.fullmatch(r"[+-]?[\d,]*\.?\d+", value.strip()) is not None


def to_number(value):
    """숫자로 읽을 수 없으면 None"""
    if not is_number(value):
        return None
    if isinstance(value, str):
        text = value.strip()
        # 1,23처럼 자리가 이상한 쉼표는 읽지 않는다.
        if "," in text and not re.fullmatch(r"[+-]?\d{1,3}(,\d{3})+(\.\d+)?", text):
            return None
        return float(text.replace(",", ""))
    return float(value)


def is_empty(value):
    return value is None or (isinstance(value, str) and not value.strip())


def open_sheets(file_name, data):
    """보이는 시트를 모두 읽는다. 합친 칸은 모든 칸에 같은 값을 넣는다."""
    if len(data) > MAX_FILE_BYTES:
        raise ImportFileError("파일이 2MB보다 큽니다.")

    extension = file_name.lower().rsplit(".", 1)[-1]
    if extension == "csv":
        sheets = [Sheet("CSV", _read_csv(data))]
    elif extension == "xlsx":
        sheets = _read_xlsx(data)
    else:
        raise ImportFileError("xlsx와 csv 파일만 읽을 수 있습니다.")

    if sum(len(row) for sheet in sheets for row in sheet.rows) > MAX_CELLS:
        raise ImportFileError("칸이 20만 개보다 많습니다.")
    return sheets


def _read_csv(data):
    for encoding in ("utf-8-sig", "cp949"):
        try:
            text = data.decode(encoding)
            break
        except UnicodeDecodeError:
            continue
    else:
        raise ImportFileError("CSV의 문자 인코딩을 읽을 수 없습니다.")
    try:
        return list(csv.reader(io.StringIO(text)))
    except csv.Error as error:
        raise ImportFileError("CSV를 읽을 수 없습니다.") from error


def _read_xlsx(data):
    try:
        # 압축을 풀면 매우 커지는 파일은 열기 전에 막는다.
        with zipfile.ZipFile(io.BytesIO(data)) as archive:
            if sum(item.file_size for item in archive.infolist()) > MAX_UNZIPPED_BYTES:
                raise ImportFileError("압축을 푼 크기가 50MB보다 큽니다.")
        values = load_workbook(io.BytesIO(data), data_only=True)
        formulas = load_workbook(io.BytesIO(data))
    except ImportFileError:
        raise
    except Exception as error:
        raise ImportFileError("엑셀 파일을 열 수 없습니다.") from error

    sheets = []
    for sheet in values.worksheets:
        if sheet.sheet_state != "visible":
            continue
        if sheet.max_row * sheet.max_column > MAX_CELLS:
            raise ImportFileError("칸이 20만 개보다 많습니다.")

        rows = [list(row) for row in sheet.iter_rows(values_only=True)]
        for r, row in enumerate(formulas[sheet.title].iter_rows(values_only=True)):
            for c, formula in enumerate(row):
                # 계산 결과가 저장되지 않은 수식을 빈칸으로 넘기지 않는다.
                if isinstance(formula, str) and formula.startswith("=") and rows[r][c] is None:
                    rows[r][c] = "계산 결과 없는 수식"

        merges = []
        for area in sheet.merged_cells.ranges:
            top, left, bottom, right = area.min_row - 1, area.min_col - 1, area.max_row - 1, area.max_col - 1
            merges.append((top, left, bottom, right))
            for r in range(top, min(bottom + 1, len(rows))):
                for c in range(left, min(right + 1, len(rows[r]))):
                    rows[r][c] = rows[top][left]
        sheets.append(Sheet(sheet.title, rows, merges))
    return sheets


def _is_date(value):
    return isinstance(value, datetime.date) or (
        isinstance(value, str) and re.fullmatch(r"(19|20)\d{2}\s*[.\-/년]\s*\d{1,2}\s*월?.*", value.strip()) is not None)


def find_header(sheet):
    """숫자가 있고 숫자나 날짜가 두 칸 이상인 첫 줄을 찾아, 그 바로 위의 줄을 열 이름으로 본다."""
    for r, row in enumerate(sheet.rows):
        numbers = sum(is_number(v) for v in row)
        if numbers and numbers + sum(_is_date(v) for v in row) >= 2:
            for above in range(r - 1, -1, -1):
                filled = [v for v in sheet.rows[above] if not is_empty(v)]
                if len(filled) >= 2:
                    return above
            return None
    return None


def _text(value):
    return "" if is_empty(value) else re.sub(r"\s+", " ", str(value)).strip()


def _column_names(sheet, header):
    names = [_text(v) for v in sheet.rows[header]]
    # 열 이름이 두 줄이면 윗줄 이름을 앞에 붙인다. 위아래로 합친 칸이 있을 때만 두 줄로 본다.
    two_lines = any(top < header <= bottom for top, _, bottom, _ in sheet.merges)
    if two_lines:
        parents = [_text(v) for v in sheet.rows[header - 1]]
        names = [name if parent in ("", name) else f"{parent} {name}".strip() for parent, name in zip(parents, names)]
    return names


def _unit_in(text):
    return {"KG" if u.lower() in ("kg", "㎏", "킬로그램") else "TON" for u in UNIT_PATTERN.findall(text)}


def find_unit(sheet, header, names):
    texts = list(names)
    texts += [_text(v) for row in sheet.rows[:header] for v in row]
    texts += [_text(v) for row in sheet.rows[header + 1:] for v in row if isinstance(v, str) and "단위" in v]
    # "톤/일"처럼 읽을 수 없는 단위가 하나라도 있으면 사람이 확인하게 한다.
    if any(re.search(r"(천|백|만)\s*(톤|t|kg|㎏)|(톤|t|kg|㎏)\s*/", text, re.IGNORECASE) for text in texts):
        return None
    units = set().union(*map(_unit_in, texts))
    return units.pop() if len(units) == 1 else None


def find_regions(texts):
    found = set()
    for text in texts:
        for province, region in REGION_PATTERN.findall(text):
            found.add(f"{province.strip()} {region}".strip())
        found.update(REGION_AFTER_BUSAN.findall(text))
    return sorted(found)


def read_table(file_name, data):
    """표가 있는 첫 시트를 읽는다."""
    sheets = open_sheets(file_name, data)
    tables = [(sheet, find_header(sheet)) for sheet in sheets]
    tables = [(sheet, header) for sheet, header in tables if header is not None]
    if not tables:
        raise ImportFileError("숫자가 있는 표를 찾지 못했습니다.")

    sheet, header = tables[0]
    names = _column_names(sheet, header)
    rows = []
    for r, row in enumerate(sheet.rows[header + 1:], start=header + 2):
        if not all(is_empty(v) for v in row):
            rows.append((r, list(row) + [None] * (len(names) - len(row))))

    texts = [_text(v) for row in sheet.rows for v in row if isinstance(v, str)]
    return Table(
        sheet=sheet.name,
        header_row=header + 1,
        names=names,
        rows=rows,
        unit=find_unit(sheet, header, names),
        regions=find_regions(texts),
        other_sheets=[other.name for other, _ in tables[1:]],
    )


def describe_columns(table, count=3):
    """열마다 이름과 서로 다른 값 몇 개. 역할을 정할 때 이것만 본다."""
    columns = {}
    for c, name in enumerate(table.names):
        examples = []
        for _, row in table.rows:
            if not is_empty(row[c]) and row[c] not in examples:
                examples.append(row[c])
            if len(examples) == count:
                break
        if name or examples:
            columns[get_column_letter(c + 1)] = {"name": name, "examples": examples}
    return columns
