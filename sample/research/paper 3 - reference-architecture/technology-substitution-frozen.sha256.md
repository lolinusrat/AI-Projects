# Technology-substitution materials — frozen before the substitution

Recorded 2026-09-05 09:41 UTC. The protocol, the interface inventory it measures against, and
the script that produced that inventory were all fixed before realization B was
stood up and before any file was substituted. Re-run

```
shasum -a 256 technology-substitution-protocol.md technology-substitution.before.sha256 freeze_interface_inventory.py
```

to confirm none was edited afterwards.

```
eaf260db41121e9666ca6d749d43002b888d1a4ec32c2f2a309b4bc55a372c11  technology-substitution-protocol.md
3d13c250421186f297abe882fb1694f7ac5e83616b3b2c529b4cbf463207b11d  technology-substitution.before.sha256
5755805c40d126fbc756aeff78e99eac6759a2134e7c485d7ec6c04665e07e4b  freeze_interface_inventory.py
```

`technology-substitution-results.md` does not exist yet. Its absence at this
timestamp is the evidence that the protocol preceded the result; it is written
only after step 6 of the protocol's procedure.
