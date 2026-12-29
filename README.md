# Quarkus Decionis

Check an AI agent's action against your policy before a CDI method runs.

Quarkus Security decides who the caller is, and the Quarkus LangChain4j guardrails check what goes
into and comes out of the model. This extension checks the action itself: may this agent disburse
this loan, at this amount, now, or does a person have to approve it first?

Put `@DecionisGate` on a CDI bean method an agent can reach, such as a method exposed as a tool.
Before the method runs, the extension asks a policy authority:

| Answer | What happens |
| --- | --- |
| allowed | The method runs once. `DecionisDecisionContext.current()` holds the decision inside it. |
| held for a person's approval | The method does not run. `DecionisBlockedException` carries the decision. |
| refused | The method does not run. `DecionisBlockedException` carries the decision. |
| no answer | The method does not run. `DecionisException`: calls fail closed. |

The authority can be [AgentSafe](https://github.com/decionis/agentsafe), an open-source
(Apache-2.0) authority you run next to your service with your own signed policy, so nothing leaves
your network. It can also be the hosted Decionis service. Both go through the same
`quarkus.decionis.*` configuration.

```java
@ApplicationScoped
public class LoanDesk {
    @DecionisGate(action = "disburse_loan")
    public Disbursement disburse(@DecionisArgument("loan_id") String loanId,
            @DecionisArgument("amount") BigDecimal amount, String note) {
        // Runs only within the authority your policy gives the agent.
    }
}
```

```properties
# An AgentSafe authority you run yourself
quarkus.decionis.authority=local
quarkus.decionis.local.url=http://127.0.0.1:8787
quarkus.decionis.local.api-key-file=/run/secrets/agentsafe-authority-key
quarkus.decionis.tenant-id=6f1d2c4e-0a8b-4c3d-9e7f-1a2b3c4d5e6f
```

The policy sees the action, the caller and the arguments marked `@DecionisArgument`: here the loan
and the amount, never the note. The caller is the authenticated `SecurityIdentity` when the
application uses Quarkus Security, and the application's own `quarkus.decionis.actor-id` otherwise.
The gate runs after `@RolesAllowed` and `@PermissionsAllowed`, so a caller they refuse never
reaches the authority.

The full guide, with every property, is in [`docs/modules/ROOT/pages/index.adoc`](docs/modules/ROOT/pages/index.adoc).

## Status

Proposed for Quarkiverse in [quarkusio/quarkus#59636](https://github.com/quarkusio/quarkus/issues/59636),
as `io.quarkiverse.decionis:quarkus-decionis`. It is not released yet, and it is marked
experimental until native mode is tested.

- `runtime/`: `@DecionisGate`, its interceptor, `quarkus.decionis.*` configuration, and the
  clients, on [`com.decionis:decionis-java`](https://central.sonatype.com/artifact/com.decionis/decionis-java)
  (MIT, Maven Central).
- `deployment/`: the build steps, and tests that start a Quarkus application: an allowed call
  runs once, a refusal never runs, the policy decides on a marked argument, the caller is the actor, no answer fails closed, and an unconfigured application starts
  and refuses gated calls with a message naming the missing property.
- `docs/`: the Antora guide.

## Build

Java 21:

```bash
mvn verify
```

## License

Apache-2.0. The Java SDK it calls is MIT.
