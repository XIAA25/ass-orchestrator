# ass-orchestrator

Backend of **the ASS** (Arcade Scheduling System), a queueing system for home arcades. Successor of
Queueing-System-v3 (private repository), which followed
[queueing-system-home-arcade-v2](https://github.com/XIAA25/queueing-system-home-arcade-v2).

Java 21 · Spring Boot · Maven multi-module · PostgreSQL · Flyway.

One deployable ("orchestrator") made of modules. Any feature module (queue, gacha, dinner,
achievements) can later become its own service without changing its callers.

## Documentation

- [AGENTS.md](AGENTS.md): rules for contributors and AI agents (start here)
- [Architecture](docs/architecture.md): modules, dependency rules, extraction path
- [Java implementation and review contract](docs/java-contract.md): coding rules
- [Decisions](docs/decisions/README.md): architecture decision records

Product specifications, glossary and open questions live in the stack repository:
[arcade-scheduling-system](https://github.com/XIAA25/arcade-scheduling-system).

## License

MIT, see [LICENSE](LICENSE).
