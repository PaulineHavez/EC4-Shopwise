"""
REST API exposing the recommendations of each model.

Run:
    uvicorn api:app --reload
Then open http://127.0.0.1:8000/docs for the interactive documentation.
"""
from contextlib import asynccontextmanager
from typing import Optional

from fastapi import FastAPI, HTTPException, Query

from data_loader import load_data
from recommandation.best_sellers import BestSellers
from recommandation.item_based import ItemBased

MODEL_FACTORIES = {
    "bestsellers": lambda: BestSellers(by="orders"),
    "itembased": lambda: ItemBased(method="cosine"),
}

# Filled once at startup: models are trained a single time, not per request
state = {}


@asynccontextmanager
async def lifespan(app):
    data = load_data()
    state["products"] = data["products"].set_index("id")
    state["models"] = {name: make().fit(data) for name, make in MODEL_FACTORIES.items()}
    yield
    state.clear()


app = FastAPI(title="RecoService", version="1.0", lifespan=lifespan)


def _product(pid):
    """Public product fields (hidden columns like 'univers' are not exposed)."""
    p = state["products"].loc[pid]
    return {"id": int(pid), "name": p["name"], "price": float(p["price"]), "status": p["status"]}


@app.get("/health")
def health():
    return {"status": "ok"}


@app.get("/models")
def list_models():
    return {"models": list(state["models"])}


@app.get("/recommendations/{model_name}")
def recommend(
    model_name: str,
    product_id: Optional[int] = Query(None, description="viewed product (empty = home page)"),
    k: int = Query(5, ge=1, le=20, description="number of recommendations"),
):
    model = state["models"].get(model_name)
    if model is None:
        raise HTTPException(404, f"Unknown model '{model_name}'. Available: {list(state['models'])}")
    if product_id is not None and product_id not in state["products"].index:
        raise HTTPException(404, f"Unknown product_id {product_id}")

    recos = model.recommend(product_id, k=k)
    return {
        "model": model_name,
        "product": _product(product_id) if product_id is not None else None,
        "k": k,
        "recommendations": [_product(pid) for pid in recos],
    }
