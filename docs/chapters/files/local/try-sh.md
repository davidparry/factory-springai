# try.sh

Shell script in `ops/local`. Source: [ops/local/try.sh](../../../../ops/local/try.sh).

## The file

Starts the factory on this machine the way the README runs it locally, and leaves the admin UI up. The local profile leaves the admin API open, so the Admin token box stays empty.

```
ops/local/try.sh           Postgres, Redis, MongoDB, Kafka, the app and the admin UI
ops/local/try.sh down      stop the app, the admin UI and those containers, keeping their data
ops/local/try.sh down -v   stop them and delete the data
```

The app is the jar from mvn package -Pall-modules, on the local, jdbc and redis profiles, with Kafka for messages. Postgres, Redis, MongoDB and Kafka are the services in compose.yaml.

## Training

1. What does `try.sh` do?
2. How do you run `try.sh`?
3. Which project files does `try.sh` use?

### Answers

1. Starts the factory on this machine the way the README runs it locally, and leaves the admin UI up.
2. `ops/local/try.sh`: Postgres, Redis, MongoDB, Kafka, the app and the admin UI; `ops/local/try.sh down`: stop the app, the admin UI and those containers, keeping their data; `ops/local/try.sh down -v`: stop them and delete the data.
3. [local/compose.yaml](../cloudfoundry/local-compose-yaml.md) and [compose.yaml](compose-yaml.md).
