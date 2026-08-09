# Contributing to AgentGuard

Thank you for your interest in contributing to AgentGuard. This document outlines contribution guidelines, coding standards, pull request workflow, testing requirements, and the security vulnerability reporting policy.

---

## 1. Code of Conduct

Contributions must be respectful and constructive. Discriminatory language, harassment, or malicious contributions will result in immediate rejection.

---

## 2. Development Workflow

1. **Fork** the repository and create a feature branch from `main`.
2. **Implement** your changes following the coding standards in Section 3.
3. **Test** your changes (see Section 4).
4. **Open a Pull Request** against `main` with a clear description of the change, rationale, and affected components.

---

## 3. Coding Standards

- **Java 21 features**: Use records, sealed interfaces, and pattern matching where appropriate.
- **Spring Security principles**: Never bypass `AgentOwnershipEvaluator` or `AuthorizationEngineService` for security-sensitive code paths.
- **No hardcoded secrets**: Do not commit credentials, JWT signing keys, or database passwords.
- **Immutability**: Prefer immutable domain records and value objects.
- **Explicit null checks**: Avoid relying on implicit null semantics in collections.

---

## 4. Testing Requirements

Every pull request must include:
- **Unit tests** for business logic components using JUnit 5 + Mockito.
- **Integration tests** for gateway, authorization, and trajectory logic.
- **Security regression tests** for any modified security-sensitive code paths.

```bash
# Verify tests pass before opening a PR
mvn clean test
```

Expected output: `Tests run: 96, Failures: 0, Errors: 0, Skipped: 0`

---

## 5. Security Vulnerability Reporting

**Do NOT open public GitHub issues for security vulnerabilities.**

To report a security vulnerability:
1. Email `security@agentguard.example.com` with details.
2. Include a reproduction scenario, affected component, and severity assessment.
3. Allow a reasonable disclosure window before public disclosure.

Verified security vulnerabilities will be acknowledged and addressed within the next patch release.
