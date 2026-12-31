# 조회 도중 데이터 파일이 교체돼도 응답의 수치와 data_version이 같은 파일에서 나와야 한다.
import hashlib
import tempfile
from pathlib import Path
from unittest.mock import patch

from fastapi.testclient import TestClient

import waste_data
from main import app, load_waste_data

client = TestClient(app)

old_file = waste_data.DATA_PATH.read_bytes()
new_file = old_file.replace(b"828.81", b"928.81")

assert new_file != old_file

old_version = hashlib.sha256(old_file).hexdigest()

# 원본은 건드리지 않고 임시 폴더의 복사본으로 확인한다.
with tempfile.TemporaryDirectory() as folder:
    path = Path(folder) / "waste.csv"

    # 데이터를 읽은 직후 새 파일로 교체되는 상황을 만든다.
    def load_then_replace():
        general = load_waste_data()
        path.write_bytes(new_file)
        return general

    for url in ["/waste/history", "/predict/next"]:
        path.write_bytes(old_file)

        with patch("waste_data.DATA_PATH", path), patch(
            "main.load_waste_data",
            side_effect=load_then_replace
        ):
            response = client.get(url)

        assert response.status_code == 200
        assert response.json()["data_version"] == old_version, (
            f"{url}: 이전 데이터의 수치에 새 파일의 data_version이 붙었습니다."
        )

        print(f"[PASS] {url} 교체 중에도 data_version 일치")
