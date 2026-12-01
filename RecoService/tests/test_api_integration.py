"""
Integration tests of the recommendation REST API (api.py).

The real FastAPI app is started in-process with TestClient: real routing, real parameter
validation, real JSON. Models are trained at startup (lifespan) exactly as in production,
but on the hand-made catalogue of conftest.py, so the expected answers are known and
the tests do not depend on the CSV files, the network or a running server.
"""
import pytest
from fastapi.testclient import TestClient

import api
from conftest import BEST_SELLERS, NEVER_SOLD, PRODUCTS, UNAVAILABLE, make_raw, prepare

PUBLIC_FIELDS = {"id", "name", "price", "status"}


@pytest.fixture
def client(monkeypatch):
    # Given: the API loads the controlled catalogue instead of data/*.csv
    monkeypatch.setattr(api, "load_data", lambda: prepare(make_raw()))
    with TestClient(api.app) as client:  # "with" runs the lifespan: models are trained once
        yield client


def ids(response):
    return [p["id"] for p in response.json()["recommendations"]]


# ---------------------------------------------------------------------------
# Service endpoints
# ---------------------------------------------------------------------------
def test_health_returns_ok(client):
    response = client.get("/health")

    assert response.status_code == 200
    assert response.json() == {"status": "ok"}


def test_models_lists_the_trained_models(client):
    response = client.get("/models")

    assert response.status_code == 200
    assert response.json() == {"models": ["bestsellers", "itembased"]}


# ---------------------------------------------------------------------------
# Recommendations: nominal cases
# ---------------------------------------------------------------------------
def test_home_page_returns_the_best_sellers(client):
    response = client.get("/recommendations/bestsellers", params={"k": 3})

    assert response.status_code == 200
    body = response.json()
    assert body["model"] == "bestsellers"
    assert body["product"] is None
    assert body["k"] == 3
    assert ids(response) == BEST_SELLERS[:3]


def test_product_page_returns_the_most_co_purchased_products(client):
    response = client.get("/recommendations/itembased", params={"product_id": 1, "k": 2})

    assert response.status_code == 200
    body = response.json()
    assert body["product"] == {"id": 1, "name": "Chaussures running", "price": 111.9, "status": "disponible"}
    assert ids(response) == [2, 3]


def test_k_defaults_to_5(client):
    response = client.get("/recommendations/itembased", params={"product_id": 5})

    assert response.status_code == 200
    assert response.json()["k"] == 5
    assert len(ids(response)) == 5


def test_recommended_products_expose_only_public_fields(client):
    response = client.get("/recommendations/itembased", params={"product_id": 1})

    for product in response.json()["recommendations"]:
        assert set(product) == PUBLIC_FIELDS  # the hidden "univers" column is never exposed
        name, price, status, _ = PRODUCTS[product["id"]]
        assert (product["name"], product["price"], product["status"]) == (name, price, status)


@pytest.mark.parametrize("model", ["bestsellers", "itembased"])
def test_unavailable_product_page_works_but_never_recommends_it(client, model):
    response = client.get(f"/recommendations/{model}", params={"product_id": UNAVAILABLE, "k": 8})

    assert response.status_code == 200
    assert response.json()["product"]["status"] == "indisponible"
    assert UNAVAILABLE not in ids(response)


def test_product_never_sold_falls_back_to_best_sellers(client):
    response = client.get("/recommendations/itembased", params={"product_id": NEVER_SOLD, "k": 3})

    assert response.status_code == 200
    assert ids(response) == BEST_SELLERS[:3]


# ---------------------------------------------------------------------------
# Error cases
# ---------------------------------------------------------------------------
def test_unknown_model_returns_404_with_available_models(client):
    response = client.get("/recommendations/svd")

    assert response.status_code == 404
    assert "Unknown model 'svd'" in response.json()["detail"]
    assert "bestsellers" in response.json()["detail"]


def test_unknown_product_returns_404(client):
    response = client.get("/recommendations/itembased", params={"product_id": 999})

    assert response.status_code == 404
    assert response.json()["detail"] == "Unknown product_id 999"


@pytest.mark.parametrize("k", [0, 21, -1])
def test_k_outside_1_to_20_returns_422(client, k):
    response = client.get("/recommendations/bestsellers", params={"k": k})

    assert response.status_code == 422
    assert response.json()["detail"][0]["loc"] == ["query", "k"]


def test_product_id_that_is_not_an_integer_returns_422(client):
    response = client.get("/recommendations/itembased", params={"product_id": "abc"})

    assert response.status_code == 422
    assert response.json()["detail"][0]["loc"] == ["query", "product_id"]
