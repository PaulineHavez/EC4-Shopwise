# RecoService – Recommandation de produits

Service qui recommande des produits à un client à partir du produit qu'il consulte.
Deux modèles sont comparés : **BestSellers** (les meilleures ventes) et **ItemBased** (les produits souvent achetés ensemble).

---

## Analyse du besoin

Le commerçant souhaite proposer à ses clients des recommandations de produits, construites à partir de son **catalogue** et de l'**historique des commandes**.

**Le catalogue** est constitué à partir de la table `products`. Chaque produit possède un **status** (`disponible` ou `indisponible`) : seuls les produits disponibles peuvent être recommandés.

**Les données exploitées :**

| Table | Colonnes utilisées | Usage |
|---|---|---|
| `products` | `name`, `description`, `status` | décrire les produits et filtrer ceux qui sont disponibles |
| `orders` | `id`, `customer_id`, `date` | identifier chaque commande et la situer dans le temps |
| `order_lines` | `order_id`, `product_id`, `quantity` | savoir quels produits ont été achetés, et ensemble dans quelles commandes |

---

## Installation

```bash
python -m venv .venv
source .venv/bin/activate        # Windows : .venv\Scripts\activate
pip install pandas numpy scipy scikit-learn fastapi uvicorn faker
```

## Utilisation

```bash
python scripts/generate_data.py          # 1. générer les données dans data/
python preprocessing.py                  # 2. (optionnel) audit et nettoyage des données
python try_model.py --model item         # 3. voir des recommandations
python try_model.py 41 --model item      #    ... pour le produit 41
python evaluate.py                       # 4. comparer les deux modèles
uvicorn api:app --reload                 # 5. lancer l'API
```

## API

L'API charge les données et entraîne les modèles **une seule fois au démarrage**, puis répond instantanément.
Documentation interactive : http://127.0.0.1:8000/docs

| Route | Rôle |
|---|---|
| `GET /health` | vérifier que le service répond |
| `GET /models` | lister les modèles disponibles (`bestsellers`, `itembased`) |
| `GET /recommendations/{model}?product_id=41&k=5` | recommandations d'un modèle pour un produit |

- `product_id` est optionnel : sans lui, on obtient les recommandations « page d'accueil ».
- `k` va de 1 à 20 (5 par défaut).
- Modèle ou produit inconnu → erreur `404` ; `k` hors limites → erreur `422`.

Exemple :

```bash
curl "http://127.0.0.1:8000/recommendations/itembased?product_id=41&k=3"
```

```json
{
  "model": "itembased",
  "product": {"id": 41, "name": "Râteau", "price": 19.91, "status": "disponible"},
  "k": 3,
  "recommendations": [
    {"id": 38, "name": "Graines de tomates", "price": 3.03, "status": "disponible"},
    {"id": 35, "name": "Arrosoir 10L", "price": 16.28, "status": "disponible"},
    {"id": 37, "name": "Terreau universel", "price": 8.74, "status": "disponible"}
  ]
}
```

## Organisation du projet

| Fichier | Rôle |
|---|---|
| `scripts/generate_data.py` | génère les données fictives |
| `data_loader.py` | charge les données (déjà nettoyées) + interface commune `Recommender` |
| `preprocessing.py` | vérifie et nettoie les données |
| `recommandation/best_sellers.py` | modèle BestSellers |
| `recommandation/item_based.py` | modèle ItemBased |
| `try_model.py` | tester un modèle à la main |
| `evaluate.py` | évaluer et comparer les modèles |
| `api.py` | API REST qui expose les recommandations |

---

## Les données

Les données sont **générées** : 52 produits, 1 000 clients, 20 000 commandes.
On y a caché une « vérité » que les modèles doivent retrouver seuls :

- les produits sont répartis en **5 univers** : running, bureau, cuisine, jardin, gaming ;
- chaque client a un **univers préféré** : ~80 % de ses achats y sont, ~20 % ailleurs au hasard (le bruit) ;
- quelques produits se vendent **beaucoup plus** que les autres ;
- ~10 % des produits sont **indisponibles**.

Les colonnes `univers` (produits) et `univers_prefere` (clients) ne sont **jamais utilisées par les modèles** : elles servent seulement à vérifier les résultats.

### Nettoyage

Le nettoyage est fait à un seul endroit (`preprocessing.py`), appelé automatiquement par `load_data()`, pour que tous les modèles voient exactement les mêmes données.

| Problème | Décision |
|---|---|
| Ligne en double | supprimée |
| `id` en double | on garde la première |
| Prix manquant, non numérique ou ≤ 0 | produit supprimé |
| Nom manquant | produit supprimé |
| Description manquante | gardée, remplacée par un texte vide |
| Status mal écrit (majuscules, espaces) | corrigé |
| Status inconnu | mis à `indisponible` (par prudence) |
| Quantité manquante ou ≤ 0 | ligne de commande supprimée |
| Ligne vers un produit ou une commande inexistants | supprimée |
| Commande sans aucune ligne | supprimée |
| Date invalide | gardée (non utilisée par les modèles) |

> Attention : supprimer un produit supprime aussi toutes ses lignes de commande.

---

## Les modèles

Les deux modèles ont la même interface :

```python
model.fit(data)                        # apprendre à partir des données
model.recommend(product_id, k=5)       # renvoyer k produits recommandés
```

Et respectent les mêmes règles : ils ne recommandent **jamais le produit consulté** ni un **produit indisponible**, et renvoient **toujours k produits**.

But de l'interface : prévoir une évolution simple du module recommandation, chaque nouveau modèle devra implémenter cette interface.

### 1. BestSellers – « Les plus vendus »

**L'idée :** recommander les produits qui se vendent le plus, à tout le monde.

**Comment ça marche :**
1. On compte, pour chaque produit, le nombre de commandes qui le contiennent.
2. On trie du plus vendu au moins vendu.
3. On retire les produits indisponibles.
4. On renvoie les `k` premiers (sans le produit consulté).

**Exemple :** quel que soit le produit consulté, on propose Râteau, Webcam HD, Ceinture porte-bidon…

| ✅ Points forts | ❌ Limites |
|---|---|
| Très simple | Pas personnalisé : la même liste pour tous |
| Marche même sans historique (nouveau produit, page d'accueil) | Propose un râteau à quelqu'un qui regarde des chaussures de running |

Il sert de **point de comparaison** : tout modèle plus élaboré doit faire mieux que lui.

> Deux façons de compter les ventes ont été comparées : en **quantité** vendue ou en **nombre de commandes**. Le classement est quasi identique ici (la quantité est tirée au hasard entre 1 et 3). On garde le **nombre de commandes**, qui mesure mieux combien de clients sont intéressés.

### 2. ItemBased – « Les clients qui ont acheté ce produit ont aussi acheté… »

**L'idée :** deux produits sont proches s'ils sont **souvent achetés dans les mêmes commandes**.
Le modèle ne lit ni les noms, ni les descriptions : il apprend uniquement du comportement d'achat.

**Comment ça marche :**

1. On construit un grand tableau **produits × commandes** : 1 si le produit est dans la commande, 0 sinon.

   ```
                 cmd1  cmd2  cmd3  cmd4
   Râteau          1     0     1     0
   Arrosoir        1     0     1     0
   Clavier         0     1     0     1
   ```

2. On compare les lignes deux à deux avec la **similarité cosinus** : un score de 0 (jamais achetés ensemble) à 1 (toujours achetés ensemble). Ici, Râteau et Arrosoir sont très proches, Râteau et Clavier pas du tout.

3. Pour un produit consulté, on renvoie les `k` produits **les plus proches** (disponibles, et sans le produit lui-même).

**Exemple :** pour le Râteau, on propose Graines de tomates, Arrosoir, Terreau, Gants de jardinage, Transplantoir.

**Quand il ne peut pas répondre**, il se replie sur **BestSellers** :
- aucun produit consulté (page d'accueil) ;
- produit jamais vendu (nouveauté) : il n'est pas dans le tableau ;
- pas assez de produits achetés avec lui : on complète la liste.

| ✅ Points forts | ❌ Limites |
|---|---|
| Recommandations pertinentes, liées au produit consulté | Ne sait rien d'un produit qui n'a jamais été vendu |
| Découvre seul les univers de produits | Le tableau de similarité grossit très vite avec le nombre de produits |

> Pour un très gros catalogue, une variante `ItemBased(method="knn")` (avec `NearestNeighbors`) calcule les voisins à la demande au lieu de stocker tout le tableau. Elle donne les mêmes résultats.

---

## Évaluation

### Méthode

- **Découpage dans le temps :** les modèles apprennent sur les **80 % de commandes les plus anciennes** (16 000) et sont testés sur les **20 % les plus récentes** (4 000), qu'ils n'ont jamais vues. Le catalogue produits est commun aux deux.
- **Protocole :** dans chaque commande de test, on montre un produit au modèle et on cache les autres. Le modèle doit retrouver les produits cachés. On répète pour chaque produit de chaque commande (11 246 essais).
- **Métriques :**
  - **hit rate@k** : au moins un bon produit dans les k recommandations ?
  - **precision@k** : quelle part des k recommandations était vraiment achetée ?
  - **recall@k** : quelle part des produits achetés a été retrouvée ?

### Résultats

| k = 5 | hit rate | precision | recall |
|---|---|---|---|
| BestSellers | 70,5 % | 18,5 % | 36,9 % |
| **ItemBased** | **77,0 %** | **29,1 %** | **56,7 %** |

| k = 10 | hit rate | precision | recall |
|---|---|---|---|
| BestSellers | 78,4 % | 13,5 % | 52,2 % |
| **ItemBased** | **89,9 %** | **19,9 %** | **77,3 %** |

### Conclusion

- **ItemBased gagne nettement** : il retrouve 57 % des produits réellement achetés, contre 37 % pour BestSellers.
- **BestSellers reste un adversaire sérieux** : avec peu de produits et quelques produits très populaires, proposer les meilleures ventes tombe souvent juste.
- **ItemBased n'atteint pas 100 %** : c'est normal : ~20 % des achats sont du bruit, impossible à prédire.
- Les deux modèles sont **complémentaires** : ItemBased pour les pages produit, BestSellers pour la page d'accueil et les nouveaux produits.
