from fastapi.testclient import TestClient

from app.main import criar_app


def test_health():
    client = TestClient(criar_app())
    resp = client.get("/health")
    assert resp.status_code == 200
    assert resp.json() == {"status": "UP"}
