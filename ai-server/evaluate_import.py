# 시험 파일의 정답과 비교해 파일 정리 결과를 잰다.
# 사용법: python evaluate_import.py dev   (만들면서 쓰는 20개)
#         python evaluate_import.py final (마지막 측정용 10개)
import datetime
import json
import sys
from pathlib import Path

import pandas as pd

from import_rules import suggest_roles
from import_table import ImportFileError, describe_columns, read_table
from import_values import check_values, read_values

BASE_DIR = Path(__file__).resolve().parent
SAMPLES = BASE_DIR / "import_samples"
TODAY = datetime.date(2026, 12, 31)


def load_annual(region):
    table = pd.read_csv(BASE_DIR.parent / "data/processed/region/annual_waste.csv", encoding="utf-8-sig")
    columns = {"GENERAL": "mixed_ton", "FOOD": "food_ton", "RECYCLABLE": "recyclable_ton"}
    return {
        (int(row["year"]), kind): row[column]
        for _, row in table[table["district"] == region].iterrows() for kind, column in columns.items()
    }


def run_file(path, region, suggest):
    table = read_table(path.name, path.read_bytes())
    roles = suggest(describe_columns(table))
    result = read_values(table, roles)
    check_values(result, table, region, path.name, TODAY, annual=load_annual(region))
    return table, roles, result


def evaluate(folder, suggest=suggest_roles):
    answers = json.loads((SAMPLES / "answers.json").read_text(encoding="utf-8"))
    reports = []
    for name, answer in answers.items():
        if not name.startswith(folder + "/"):
            continue
        try:
            table, roles, result = run_file(SAMPLES / name, answer["region"], suggest)
        except ImportFileError as error:
            reports.append({
                "file": name, "roles_ok": False, "wrong_roles": str(error), "header_ok": False, "unit_ok": False,
                "should_block": bool(answer["block"]), "blocks": ["FILE_ERROR"], "reason_ok": False,
                "wrong_saved": 0, "missing": 0, "complete": False,
            })
            continue
        expected = {(m, k): a for m, k, a in answer["values"]}
        actual = {(v["month"], v["waste_type"]): v["amount_ton"] for v in result.values}
        blocks = {p.code for p in result.problems if p.blocks}
        saved = {} if blocks else actual
        reports.append({
            "file": name,
            "roles_ok": roles == answer["roles"],
            "wrong_roles": {c: (roles.get(c), r) for c, r in answer["roles"].items() if roles.get(c) != r},
            "header_ok": table.header_row == answer["header_row"],
            "unit_ok": table.unit == answer["unit"],
            "should_block": bool(answer["block"]),
            "blocks": sorted(blocks),
            "reason_ok": set(answer["block"]) <= blocks,
            # 검사를 지나 저장될 값 중 정답과 다른 수
            "wrong_saved": sum(abs(expected.get(k, float("inf")) - a) > 0.0011 for k, a in saved.items()),
            "missing": 0 if blocks else len(expected.keys() - saved.keys()),
            "complete": not answer["block"] and not blocks and saved.keys() == expected.keys(),
        })
    return reports


def print_reports(reports):
    for r in reports:
        good = r["roles_ok"] and r["header_ok"] and r["unit_ok"] and (r["reason_ok"] if r["should_block"] else r["complete"])
        print("O" if good else "X", r["file"], "" if good else
              {k: r[k] for k in ("wrong_roles", "header_ok", "unit_ok", "blocks", "wrong_saved", "missing")})
    ok = [r for r in reports if not r["should_block"]]
    block = [r for r in reports if r["should_block"]]
    print()
    print(f"역할을 모두 맞힌 파일: {sum(r['roles_ok'] for r in reports)} / {len(reports)}")
    print(f"끝까지 맞게 읽은 파일: {sum(r['complete'] and not r['wrong_saved'] for r in ok)} / {len(ok)}")
    print(f"막아야 할 파일을 막은 수: {sum(bool(r['blocks']) for r in block)} / {len(block)}")
    print(f"검사를 지나 저장될 틀린 값: {sum(r['wrong_saved'] for r in reports)}개")
    print(f"읽지 못하고 빠진 값: {sum(r['missing'] for r in reports)}개")


if __name__ == "__main__":
    if len(sys.argv) != 2 or sys.argv[1] not in ("dev", "final"):
        sys.exit("사용법: python evaluate_import.py dev|final")
    print_reports(evaluate(sys.argv[1]))
