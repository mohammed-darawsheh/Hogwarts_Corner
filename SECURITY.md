# Security Notes

## Database credentials

Database credentials are deliberately excluded from source control. The application reads these variables at runtime:

- `DB_URL`
- `DB_USER`
- `DB_PASSWORD`

Do not replace them with real values in committed source files.

## Password storage

Staff passwords are hashed with BCrypt before storage. Plain-text passwords should never be inserted into the database or committed to the repository.

## Before publishing

- Do not commit `.env` files, private keys, certificates, database exports, or production data.
- Review `git diff --cached` before every public push.
- Run `python scripts/pre_publish_check.py` from the repository root.
- If a real credential was ever committed to Git history, removing it from the current file is not enough: rotate/revoke the credential and clean the repository history if necessary.
