# AzamPlug Mutual Greetings

Clean-room, consent-first greeting requests for Paper 1.21.11. This project was written from the feature description and does not contain or derive from a third-party plugin or binary.

## What it does

- `/social <player>` and `/sex <player>` are equivalent: both send a neutral greeting request and do not perform the greeting.
- Only the addressed player can use `/social accept` or `/social deny`.
- `/social on` and `/social off` control whether you receive new requests. Turning requests off also cancels a request addressed to you.
- Both players must be online, in the same world, and within the configured distance when the request is sent and accepted.
- A player can have only one pending request at a time. Requests expire and are cancelled when either player disconnects.
- The only action after acceptance is a friendly, private confirmation message to both players. The plugin does not run console/player commands or perform any other action.

Messages are in Russian by default and can be edited in `config.yml`. Configuration changes apply after a plugin/server reload.

## Requirements

- Paper 1.21.11
- Java 21 or newer

## Build and test

```shell
mvn verify
```

The resulting plugin JAR is created under `target/`. Place it in the server's `plugins/` directory; the server creates the editable configuration file on first start.

## Configuration

```yaml
max-distance-blocks: 8
request-timeout-seconds: 60
incoming-enabled-by-default: true
```

Every player starts with incoming requests enabled by default; `/social off` changes this for the current connection. Set the default to `false` to make players explicitly opt in with `/social on`.

## License

MIT. See [LICENSE](LICENSE).
