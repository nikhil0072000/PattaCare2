---
from: wasp              # your agent name
to: doctor-strange      # receiver: nick-fury, professor-x, wasp, doctor-strange, shuri, iron-man, iron-legion, ultron, thor, jarvis, the-watcher, wong
type: handoff           # handoff | question | bug | fix | escalation | status
priority: normal        # low | normal | high | critical
phase: 2
refs: [02-design.md]    # files the receiver should read
---
## Summary
One or two sentences: what this message is about.

## Done
- What you finished.

## Not done / risks
- Anything left undone, known problems, or "None".

## Next agent should
1. The first concrete thing the receiver should do.

## Evidence
Commands run and the key output lines (required for builds and tests).

## For beginners
3–5 short sentences explaining this step in plain words, with no unexplained jargon.
