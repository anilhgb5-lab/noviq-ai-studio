# Universal Capability Protocol (UCP) — Initial Specification

UCP gives every built-in utility and future integration a common registration, execution, and result contract.

## Capability descriptor
A capability declares:
- Stable ID and semantic version
- Name, category, and purpose
- Input/output schema
- Network and Android permission requirements
- Whether user confirmation is required
- Data sensitivity and external transfer behavior
- Cancellation, timeout, and retry support

## Example manifest

```json
{
  "id": "noviq.text.translate",
  "name": "Text Translation",
  "version": "1.0.0",
  "category": "communicate",
  "description": "Translate user-provided text between supported languages",
  "inputSchema": {
    "type": "object",
    "required": ["text", "targetLanguage"],
    "properties": {
      "text": {"type": "string"},
      "sourceLanguage": {"type": "string"},
      "targetLanguage": {"type": "string"}
    }
  },
  "outputSchema": {
    "type": "object",
    "required": ["translatedText"],
    "properties": {"translatedText": {"type": "string"}}
  },
  "execution": {
    "mode": "local_or_remote",
    "requiresNetwork": false,
    "requiresConfirmation": false,
    "supportsCancellation": true
  },
  "permissions": [],
  "privacy": {
    "dataSensitivity": "user_content",
    "externalTransfer": "provider_dependent"
  }
}
```

## Execution contract
A capability receives validated input and a task context; returns success, failure, or cancellation; never hides network use or external side effects; and must honor cancellation where possible.

## Workflow statuses
`Draft`, `AwaitingApproval`, `Running`, `Succeeded`, `PartiallySucceeded`, `Failed`, `Cancelled`.

## Guardrails
- Confirm before purchases, bookings, sending messages, deleting user data, uploading sensitive content, or changing external records.
- Validate input and output against declared schemas.
- Bound retries and execution time.
- Report partial completion honestly.
- Keep capability IDs stable; breaking changes require a version increment.