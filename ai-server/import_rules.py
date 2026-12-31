# 열 이름 사전으로 각 열의 역할을 정한다. AI를 쓰지 않는 방식이며, AI와 비교하는 기준이 된다.
import datetime
import re

from import_table import is_number

ROLES = [
    "YEAR", "MONTH", "WASTE_TYPE_NAME", "AMOUNT", "AMOUNT_OF_ONE_MONTH",
    "AMOUNT_GENERAL", "AMOUNT_FOOD", "AMOUNT_RECYCLABLE", "PLACE", "OTHER",
]

TYPE_WORDS = {
    "GENERAL": ["일반쓰레기", "생활쓰레기", "종량제"],
    "FOOD": ["음식물"],
    "RECYCLABLE": ["재활용"],
    # 읽지 않는 종류
    "SKIP": ["대형폐기물", "연탄재", "건설폐기물", "폐가전", "공사장"],
}

MONTH_HEADER = re.compile(r"(?:(\d{4})\s*[년.\-/]\s*)?(\d{1,2})\s*월")


def find_waste_type(name):
    """이름이 가리키는 종류. 모르거나 두 종류가 섞여 있으면 None"""
    text = re.sub(r"\s+", "", str(name))
    found = {kind for kind, words in TYPE_WORDS.items() if any(word in text for word in words)}
    return found.pop() if len(found) == 1 else None


def parse_month_header(name):
    """'1월'은 (None, 1), '2025년 1월'은 (2025, 1)"""
    match = MONTH_HEADER.fullmatch(name.strip())
    if not match or not 1 <= int(match[2]) <= 12:
        return None
    return (int(match[1]) if match[1] else None), int(match[2])


def suggest_role(name, examples):
    text = re.sub(r"\s+|\(.*?\)", "", name)
    # "미집계" 같은 글자가 섞여 있어도 수거량 열로 본다. 글자가 있는 칸은 읽을 때 막는다.
    numeric = any(is_number(v) for v in examples)

    if parse_month_header(name):
        return "AMOUNT_OF_ONE_MONTH"
    if re.search(r"(년|년도|연도|연월|년월|일자|날짜)$", text):
        return "YEAR"
    if text.endswith("월") and all(re.fullmatch(r"\d{1,2}월?", str(v).strip()) for v in examples):
        return "MONTH"
    if re.search(r"아파트|단지명|행정동|읍면동|동명", text):
        return "PLACE"
    kind = find_waste_type(name)
    if kind and kind != "SKIP" and numeric:
        return f"AMOUNT_{kind}"
    if examples and not numeric and any(find_waste_type(v) for v in examples if not isinstance(v, datetime.date)):
        return "WASTE_TYPE_NAME"
    if numeric and re.search(r"(배출|수거|처리|발생|수집)량", text):
        return "AMOUNT"
    return "OTHER"


def suggest_roles(columns):
    return {letter: suggest_role(c["name"], c["examples"]) for letter, c in columns.items()}
