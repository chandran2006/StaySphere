# StaySphere documentation

| Folder | Document | Purpose |
| --- | --- | --- |
| `architecture/` | `README.md` | System layers, request flow, security model, Java vs PL/SQL ownership, design decisions |
| `database/` | `README.md` | Schema catalogue, constraints, indexes, transactions, install/rollback, PL/SQL exception reference |
| `database/` | `er-diagram.md` | Mermaid ER diagram and relationship notes |
| `api/` | `README.md` | REST endpoint reference with payload examples and status codes |
| `api/` | `openapi.yaml` | Machine-readable OpenAPI 3.0 description (Postman/Swagger importable) |
| `user-manual/` | `README.md` | Operating instructions for each of the four roles |
| `oracle-requirements/` | `README.md` | Oracle Forms, Oracle Reports, EBS/Fusion security, BI Publisher and ESS implementation guide |
| `testing/` | `README.md` | Test strategy, executed test cases with expected/actual results, how to reproduce |

Also see the repository [README](../README.md) for installation and the database
[run_all.sql](../database/run_all.sql) installer.

## Documentation conventions

- **Implemented** means the code or script exists in this repository and has been run where stated.
- **Documented only** means the target product (Oracle Forms/Reports/Fusion/BI Publisher/ESS) was not
  available, so the guide describes exactly what to build. Such items are never described as configured.
- Screens described in the user manual are the React application, not Oracle Forms.
