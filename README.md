# Shopwise – Application Spring Boot

## Analyse du besoin métier

L'application Shopwise est une application web et mobile qui centralise la gestion des stocks, des ventes, des rendez-vous et de la fidélisation client, tout en restant simple et abordable. Cette plateforme doit notamment proposer les services suivants :

- Gestion des rendez-vous (agenda, notifications)
- Module de fidélisation (points, promotions)
- Tableau de bord analytique (ventes, fréquentation)
- Gestion des stocks (ajout, suivi, alertes)
- Enregistrement des ventes
- Recommandations pour les ventes

Côté back-end, l'ensemble de ces fonctionnalités peut se découper en modules :

- Vente
- Gestion des stocks
- Gestion des rendez-vous
- Fidélisation de la clientèle
- Tableau analytique
- Service de recommandation

## Architecture : diagramme de composants

À ce stade de la conception, les détails de l'implémentation n'étant pas encore connus, le choix a été fait de représenter les composants avec les liens de dépendance entre eux.

Le diagramme de composants joint au projet (`ComponentsDiagram.png`) représente les différents composants nécessaires à l'implémentation des fonctionnalités back-end et data :

- **Bloc Database**, avec un composant *Database* : la base de données.
- **Bloc Python API**, appartenant au bloc back-end : l'API qui met à disposition les recommandations pour les ventes.
- **Bloc Spring App** : le cœur de l'application back-end. Il comporte les composants suivants :
  - **Catalog** : composant fictif représentant le catalogue. Il est en réalité déduit des composants *Product* et *Stock*.
  - **Product** : les produits vendus par les commerçants.
  - **Stock** : les stocks des produits.
  - **Command** : les ventes réalisées par les commerçants sur leurs produits.
  - **Appointment** : les rendez-vous.
  - **Loyalty** : la fidélisation de la clientèle (points, promotions).
  - **Access for user** : composant fictif pour l'authentification (connexion) et l'inscription d'un utilisateur.
  - **Data Analysis** : les analyses des ventes et de la fréquentation.
  - **Transaction** : le paiement des commandes.
  - **User** : la gestion des utilisateurs.

## Choix de sécurité

- **Identifiants UUID** : toutes les entités ont un id UUID aléatoire au lieu d'un entier auto-incrémenté. On ne peut ni deviner les ressources voisines (`/commands/4` → `/commands/3`), ni déduire le nombre de ventes, de produits ou d'utilisateurs.
- **Authentification par JWT (OAuth2 Resource Server)** : `POST /api/auth/login` vérifie l'email et le mot de passe, puis renvoie un token JWT signé (HS256, valable 1 h) qui contient le rôle de l'utilisateur. Ce token doit être envoyé dans l'en-tête `Authorization: Bearer <token>`. Spring Security (module OAuth2 Resource Server) en valide la signature et l'expiration à chaque requête. L'API est sans session (stateless).
- **Mots de passe** : stockés hachés avec BCrypt, jamais en clair.
- **Gestion des rôles** : `CUSTOMER`, `MERCHANT`, `ADMIN`. L'inscription publique crée toujours un `CUSTOMER`.
- **Routes protégées** :

  | Route | Accès |
  |---|---|
  | `POST /api/auth/register`, `POST /api/auth/login` | public |
  | `GET /api/products/**` (consulter le catalogue) | public |
  | `POST`, `PUT`, `DELETE /api/products` (ajouter, modifier, supprimer un produit) | `MERCHANT` |
  | `POST`, `PUT`, `DELETE /api/commands` (enregistrer, modifier, supprimer une vente) | `MERCHANT` |
  | `POST`, `PUT`, `DELETE /api/stocks` | `MERCHANT` |
  | toutes les autres routes | utilisateur connecté |

- **Règles métier** : un commerçant ne peut vendre que ses propres produits. Le vendeur est toujours déduit du token, jamais lu dans la requête.
- **Erreurs explicites** : 401 si le token est absent, invalide ou expiré ; 403 si le rôle ne permet pas l'action.
