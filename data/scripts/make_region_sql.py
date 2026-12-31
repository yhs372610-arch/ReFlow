"""data/processed/region의 CSV로 Flyway용 SQL(R__region_data.sql)을 만든다.

실행: python data/scripts/make_region_sql.py
CSV를 고친 뒤 다시 실행하면, Spring Boot가 다음에 시작할 때 바뀐 값을 DB에 반영한다.
"""
import csv
from decimal import Decimal
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "data" / "processed" / "region"
TARGET = ROOT / "backend" / "src" / "main" / "resources" / "db" / "migration" / "R__region_data.sql"

# 시군구 행정코드. 이름이 같은 구(중구, 동구 등)가 다른 시에도 있어 코드로 구분한다.
REGIONS = {
    ("부산광역시", "중구"): "26110", ("부산광역시", "서구"): "26140", ("부산광역시", "동구"): "26170",
    ("부산광역시", "영도구"): "26200", ("부산광역시", "부산진구"): "26230", ("부산광역시", "동래구"): "26260",
    ("부산광역시", "남구"): "26290", ("부산광역시", "북구"): "26320", ("부산광역시", "해운대구"): "26350",
    ("부산광역시", "사하구"): "26380", ("부산광역시", "금정구"): "26410", ("부산광역시", "강서구"): "26440",
    ("부산광역시", "연제구"): "26470", ("부산광역시", "수영구"): "26500", ("부산광역시", "사상구"): "26530",
    ("부산광역시", "기장군"): "26710", ("경상남도", "김해시"): "48250",
}
WASTE_TYPES = {"일반쓰레기": "GENERAL", "음식물쓰레기": "FOOD", "재활용품": "RECYCLABLE"}
ANNUAL_COLUMNS = ["total_ton", "mixed_ton", "mixed_burnable_ton", "mixed_nonburnable_ton", "recyclable_ton",
                  "food_ton", "mixed_incinerated_ton"]


def read(name):
    with open(SOURCE / name, encoding="utf-8-sig", newline="") as file:
        return list(csv.DictReader(file))


def region_code(row):
    return REGIONS[row["province"], row["district"]]


def ton(text, places):
    """음수이거나 DB 컬럼보다 자릿수가 많으면 조용히 반올림하지 않고 멈춘다."""
    value = Decimal(text)
    if value < 0 or value != round(value, places):
        raise ValueError(f"톤 값을 확인하세요: {text}")
    return str(value)


def upsert(table, keys, columns, rows):
    """이미 있는 행은 값만 바꾸는 INSERT 문"""
    if len({row[:len(keys)] for row in rows}) != len(rows):
        raise ValueError(f"{table}에 같은 키가 두 번 있습니다.")
    values = ",\n".join("    (" + ", ".join(row) + ")" for row in rows)
    updates = ", ".join(f"{column} = new.{column}" for column in columns)
    return (f"INSERT INTO {table} ({', '.join(keys + columns)}) VALUES\n{values}\n"
            f"AS new ON DUPLICATE KEY UPDATE {updates};\n")


def main():
    regions = [(f"'{code}'", f"'{province}'", f"'{district}'") for (province, district), code in REGIONS.items()]
    annual = [(f"'{region_code(r)}'", r["year"], *(ton(r[column], 1) for column in ANNUAL_COLUMNS))
              for r in read("annual_waste.csv")]
    monthly = [(f"'{region_code(r)}'", f"'{WASTE_TYPES[r['waste_type']]}'", f"'{r['month']}-01'", ton(r["amount_ton"], 3))
               for r in read("monthly_yeongdo.csv")]
    monthly += [(f"'{region_code(r)}'", "'FOOD_RFID'", f"'{r['month']}-01'", ton(r["amount_ton"], 3))
                for r in read("monthly_food_rfid.csv")]

    sql = "\n".join([
        "-- data/scripts/make_region_sql.py가 만든 파일입니다. 직접 고치지 말고 CSV를 고친 뒤 다시 만드세요.",
        upsert("region", ["code"], ["province", "district"], regions),
        upsert("annual_waste", ["region_code", "waste_year"], ANNUAL_COLUMNS, annual),
        upsert("monthly_waste", ["region_code", "waste_type", "waste_month"], ["amount_ton"], monthly),
    ])
    TARGET.write_text(sql, encoding="utf-8", newline="\n")
    print(f"지역 {len(regions)}, 연간 {len(annual)}, 월별 {len(monthly)}행 → {TARGET.name}")


if __name__ == "__main__":
    main()
