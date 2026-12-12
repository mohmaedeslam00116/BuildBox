# Security Policy

## Supported versions

Security fixes are made against the latest code on the default branch. Users should install releases only from the official [BuildBox Releases](https://github.com/mohmaedeslam00116/BuildBox/releases) page.

## Reporting a vulnerability

Please do not disclose suspected vulnerabilities in a public issue.

Use GitHub's **Private vulnerability reporting** feature for this repository, if enabled. If it is not available, contact the repository owner through the contact options on their GitHub profile and include:

- A concise description of the vulnerability and its impact.
- The affected component, file, and version.
- Reproduction steps or a proof of concept that does not access other people's data.
- Any suggested mitigation.

Please allow reasonable time to investigate and prepare a fix before publishing details.

## Credential and signing-key handling

- Never commit access tokens, OAuth client secrets, passwords, or private signing keys.
- Store CI credentials in GitHub Actions secrets or environments.
- Revoke exposed tokens immediately.
- If a signing key is exposed, treat it as compromised and assess the impact on app updates before rotating it.
- Do not include real user data in bug reports, logs, screenshots, or test fixtures.
