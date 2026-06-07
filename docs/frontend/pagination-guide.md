# Guide de Pagination — Menko Building API

## Format standard

Tous les endpoints de liste retournent une réponse paginée :

```json
{
  "success": true,
  "data": {
    "content": [...],
    "page": 0,
    "size": 20,
    "totalElements": 150,
    "totalPages": 8,
    "first": true,
    "last": false
  }
}
```

| Champ | Type | Description |
|---|---|---|
| `content` | array | Éléments de la page courante |
| `page` | int | Numéro de page (zéro-based — commence à `0`) |
| `size` | int | Nombre d'éléments dans la page courante |
| `totalElements` | long | Nombre total d'éléments toutes pages confondues |
| `totalPages` | int | Nombre total de pages |
| `first` | boolean | `true` si c'est la première page |
| `last` | boolean | `true` si c'est la dernière page |

---

## Paramètres de requête

```
GET /api/v1/users?page=0&size=20&search=jean&active=true
```

| Paramètre | Type | Défaut | Description |
|---|---|---|---|
| `page` | int | `0` | Numéro de page (zéro-based) |
| `size` | int | `20` | Éléments par page (max `100`) |
| `search` | string | — | Recherche textuelle (varie selon endpoint) |

---

## Exemple d'utilisation

### Récupérer la première page
```
GET /api/v1/users?page=0&size=20
```

### Récupérer la page suivante
```
GET /api/v1/users?page=1&size=20
```

### Dernière page
```javascript
const lastPage = Math.ceil(totalElements / size) - 1;
// ou utiliser data.last === true pour détecter la fin
```

---

## Implémentation pagination côté frontend

```javascript
const [currentPage, setCurrentPage] = useState(0);
const PAGE_SIZE = 20;

async function loadUsers(page = 0) {
  const res = await apiCall(`/api/v1/users?page=${page}&size=${PAGE_SIZE}`);
  setUsers(res.data.content);
  setTotalPages(res.data.totalPages);
  setCurrentPage(res.data.page);
}

// Navigation
function goToNext()     { if (!data.last)  loadUsers(currentPage + 1); }
function goToPrevious() { if (!data.first) loadUsers(currentPage - 1); }
function goToPage(n)    { loadUsers(n); }
```

---

## Contraintes serveur

- `size` est limité à `100` côté serveur — toute valeur supérieure est ramenée à `100`
- `page` invalide (négatif ou au-delà du nombre de pages) retourne une page vide avec `content: []`
- Tri : par défaut `createdAt DESC` — certains endpoints exposent un paramètre `sort`
