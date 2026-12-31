# 파일 읽기, 역할대로 값 읽기, 검사를 확인한다. AI는 쓰지 않는다.
import datetime
import io
import json
import zipfile

from openpyxl import Workbook

import import_table
from evaluate_import import SAMPLES, TODAY, evaluate
from import_rules import suggest_roles
from import_table import ImportFileError, describe_columns, read_table, to_number
from import_values import check_values, parse_year, read_values

HEADER = ["연도", "월", "종량제", "음식물", "재활용"]


def make_xlsx(*sheets):
    book = Workbook()
    book.remove(book.active)
    for name, rows in sheets:
        sheet = book.create_sheet(name)
        for row in rows:
            sheet.append(row)
    data = io.BytesIO()
    book.save(data)
    return data.getvalue()


def read(rows, title="서구 수거량(톤)", region="서구", roles=None, unit=None, **known):
    table = read_table("시험.xlsx", make_xlsx(("자료", [[title]] + rows)))
    result = read_values(table, roles or suggest_roles(describe_columns(table)), unit)
    check_values(result, table, region, "시험.xlsx", TODAY, **known)
    return result, {p.code for p in result.problems if p.blocks}, {p.code for p in result.problems if not p.blocks}


def year_rows(amount=500.0, year=2025):
    return [[year, m, amount, amount / 2, amount / 4] for m in range(1, 13)]


def expect_file_error(name, data, words):
    try:
        read_table(name, data)
    except ImportFileError as error:
        assert words in str(error), error
    else:
        raise AssertionError(f"{name}: 막지 못했습니다.")


# 1. 정상 파일: 값, 단위 변환, 원본 칸 위치
result, blocks, warnings = read([HEADER] + year_rows())
assert not blocks and not warnings and len(result.values) == 36
assert result.values[0] == {"month": "2025-01", "waste_type": "GENERAL", "amount_ton": 500.0, "source_cell": "자료!C3"}
result, blocks, _ = read([HEADER] + year_rows(500123), title="서구 (단위: kg)")
assert not blocks and result.values[0]["amount_ton"] == 500.123
print("[PASS] 값과 단위 변환, 원본 칸 위치")

# 2. 숫자로 잘못 읽기 쉬운 값
assert to_number("1,234.5") == 1234.5 and to_number(" 12 ") == 12
assert all(to_number(v) is None for v in ["1,23", "nan", "inf", "-", "", True, "12톤", "1e5", None])
assert parse_year("2025") == (2025, None) and parse_year("202501") == parse_year("2025년 1월") == (2025, 1)
assert parse_year(datetime.date(2025, 3, 1)) == parse_year("2025-03-01") == (2025, 3)
assert all(parse_year(v) is None for v in ["2025-13", "작년", 25, 20251, "202500", 2025.1])
print("[PASS] 숫자와 날짜 읽기")

# 3. 저장하면 안 되는 값
for change, code in [
    (lambda r: r[3].__setitem__(2, "미집계"), "NOT_NUMBER"),
    (lambda r: r[3].__setitem__(2, "=1/0"), "NOT_NUMBER"),
    (lambda r: r[3].__setitem__(2, -1), "NEGATIVE"),
    (lambda r: r.append(list(r[0])), "DUPLICATE"),
    (lambda r: r[3].__setitem__(1, 13), "NO_MONTH"),
    (lambda r: r[3].__setitem__(0, None), "NO_YEAR"),
    (lambda r: r.append([2027, 1, 500, 250, 125]), "FUTURE_MONTH"),
]:
    rows = year_rows()
    change(rows)
    assert code in read([HEADER] + rows)[1], code
print("[PASS] 문자, 결과 없는 수식, 음수, 중복, 잘못된 날짜, 미래의 달을 막음")

# 4. 단위를 모르거나 그대로 쓸 수 없으면 막고, 사람이 고르면 읽음
for title in ["서구 수거량", "서구 수거량(천톤)", "서구 수거량(톤/일)", "서구 수거량(kg/인)", "서구 톤, kg 혼용"]:
    result, blocks, _ = read([HEADER] + year_rows(), title=title)
    assert "UNIT_UNKNOWN" in blocks and not result.values, title
result, blocks, _ = read([HEADER] + year_rows(), title="서구 수거량", unit="TON")
assert not blocks and len(result.values) == 36
print("[PASS] 단위가 없거나 애매하면 막음")

# 5. 지역 확인
for title, region, expected in [
    ("부산광역시 강서구 (톤)", "서구", True), ("부산광역시강서구 (톤)", "강서구", False),
    ("대구광역시 서구 (톤)", "서구", True), ("부산 서구 (톤)", "서구", False), ("서구, 동구 (톤)", "서구", True),
]:
    assert ("REGION_MISMATCH" in read([HEADER] + year_rows(), title=title, region=region)[1]) == expected, title
assert "REGION_NOT_FOUND" in read([HEADER] + year_rows(), title="수거량 (톤)")[2]
print("[PASS] 고른 지역과 표의 지역 비교")

# 6. 저장된 값, 연간 통계와 비교
stored = {("2025-01", "GENERAL"): 500.0}
assert "STORED_DIFFERENT" not in read([HEADER] + year_rows(), stored=stored)[1]
assert "STORED_DIFFERENT" in read([HEADER] + year_rows(501), stored=stored)[1]
annual = {(2025, "GENERAL"): 6000.0}
assert "ANNUAL_DIFFERENT" not in read([HEADER] + year_rows(), annual=annual)[1]
assert "ANNUAL_DIFFERENT" in read([HEADER] + year_rows(500_000), annual=annual)[1]
print("[PASS] 저장된 값, 연간 통계와 비교")

# 7. 사람이 확인할 것
rows = year_rows()
rows[5][2], rows[11][2] = 900, 0
del rows[7]
warnings = read([HEADER] + rows + [["합계", None, 9999, 2750, 1375]])[2]
assert {"UNUSUAL", "ZERO", "MISSING_MONTH", "TOTAL_DIFFERENT"} <= warnings, warnings
assert "TOTAL_DIFFERENT" not in read([HEADER] + year_rows() + [["합계", None, 6000, 3000, 1500]])[2]
warnings = read([HEADER + ["대형폐기물"]] + [r + [3] for r in year_rows()])[2]
assert "UNUSED_NUMBERS" in warnings
print("[PASS] 튀는 값, 0, 빠진 달, 다른 합계, 읽지 않은 열을 알림")

# 8. 역할을 잘못 고른 경우
good = dict(zip("ABCDE", ["YEAR", "MONTH", "AMOUNT_GENERAL", "AMOUNT_FOOD", "AMOUNT_RECYCLABLE"]))
for wrong, code in [
    ({"D": "AMOUNT_GENERAL"}, "ROLE_CONFLICT"), ({"C": "AMOUNT"}, "NO_AMOUNT"), ({"C": "AMOUNT_OF_ONE_MONTH"}, "NO_AMOUNT"),
    ({"A": "OTHER"}, "NO_YEAR"), ({"A": "PLACE"}, "PARTIAL_DATA"), ({"A": "AMOUNT_FOOD", "D": "YEAR"}, "NO_YEAR"),
]:
    assert code in read([HEADER] + year_rows(), roles=good | wrong)[1], (wrong, code)
print("[PASS] 잘못된 역할을 막음")

# 9. 여러 시트
table = read_table("a.xlsx", make_xlsx(("안내", [["설명"]]), ("자료", [["서구(톤)"], HEADER] + year_rows()),
                                       ("작년", [["서구(톤)"], HEADER] + year_rows(year=2024))))
assert table.sheet == "자료" and table.other_sheets == ["작년"]
print("[PASS] 표가 있는 시트를 찾고 나머지를 알림")

# 10. 받지 않는 파일
bomb = io.BytesIO()
with zipfile.ZipFile(bomb, "w", zipfile.ZIP_DEFLATED) as archive:
    archive.writestr("xl/worksheets/sheet1.xml", b"0" * (import_table.MAX_UNZIPPED_BYTES + 1))
expect_file_error("a.xlsx", bomb.getvalue(), "50MB")
expect_file_error("a.xlsx", b"not excel", "열 수 없습니다")
expect_file_error("a.xls", b"", "xlsx와 csv")
expect_file_error("a.csv", b"\xff\xff\xff", "인코딩")
expect_file_error("a.csv", b"0" * (import_table.MAX_FILE_BYTES + 1), "2MB")
expect_file_error("a.csv", b"," * (import_table.MAX_CELLS + 1), "20만")
expect_file_error("a.csv", "제목만".encode(), "표를 찾지")
print("[PASS] 너무 크거나 깨진 파일을 막음")

# 11. 사람이 역할을 바로잡으면 시험 파일을 모두 정답대로 읽음
answers = json.loads((SAMPLES / "answers.json").read_text(encoding="utf-8"))
corrected = {name: answer["roles"] for name, answer in answers.items()}
for name, answer in answers.items():
    table = read_table(name, (SAMPLES / name).read_bytes())
    result = read_values(table, corrected[name])
    check_values(result, table, answer["region"], name, TODAY)
    blocks = {p.code for p in result.problems if p.blocks}
    assert bool(blocks) == bool(answer["block"]), (name, blocks)
    # 연도가 열인 연간 자료(27번)는 월이 없다는 이유 대신 수거량 열이 없다는 이유로 막힌다.
    if not name.startswith("final/27"):
        assert set(answer["block"]) <= blocks, (name, blocks)
    if not blocks:
        actual = {(v["month"], v["waste_type"]): v["amount_ton"] for v in result.values}
        expected = {(m, k): a for m, k, a in answer["values"]}
        assert actual.keys() == expected.keys(), name
        assert all(abs(actual[k] - expected[k]) < 0.0011 for k in expected), name
print("[PASS] 역할이 맞으면 18개를 정확히 읽고 12개를 막음")

# 12. 규칙 방식의 측정 결과가 README와 같은지
for folder, roles_ok, complete in [("dev", 19, 12), ("final", 7, 3)]:
    reports = evaluate(folder)
    assert sum(r["roles_ok"] for r in reports) == roles_ok, folder
    assert sum(r["complete"] for r in reports) == complete, folder
    assert all(r["blocks"] for r in reports if r["should_block"]), folder
    assert not any(r["wrong_saved"] for r in reports), folder
print("[PASS] 규칙 방식의 측정 결과 재현")
