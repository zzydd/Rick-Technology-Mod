# Rick Technology release tooling

## Normal workflow

1. Run the normal project `build` task and confirm it succeeds.
2. Review `Release/release.properties`.
3. Double-click `Release/publish.bat`, or run `Release/publish.ps1` from an allowed PowerShell session.
4. Test the resulting JAR from `Release/output` in a normal client and a dedicated server.

The script selects the newest normal JAR from `build/libs`, runs conservative ProGuard
name obfuscation, signs the result, verifies the signature, exports the public certificate,
and writes a SHA-256 checksum.

## Private files

The following paths are ignored by Git and must not be published:

- `Release/release.properties`
- `Release/private/` (private signing key and ProGuard mappings)
- `Release/work/` (unsigned intermediate JAR)

Back up the permanent keystore and every mapping file securely. Losing the keystore prevents
future releases from using the same identity. Losing a mapping makes obfuscated crash reports
much harder to diagnose.

## Before the first real release

The generated configuration initially contains a public test password. Change both passwords,
delete `Release/private/rick-technology-release.p12`, and run the script again so it generates
a fresh permanent key. Never publish or commit the keystore or `release.properties`.

Standard Java signatures detect changes when users or tools verify them; they cannot prevent an
attacker from removing the signature. Publish the `.sha256` file, PEM certificate, and certificate
fingerprint on the official release page so players have an independent reference.
