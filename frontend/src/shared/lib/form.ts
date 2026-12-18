import { fieldErrorsByName, isApiError } from "@/shared/api/errors"

/** Field messages in the shape FieldError expects. */
export function toMessages(messages: string[] | undefined) {
  return messages?.map((message) => ({ message }))
}

/**
 * Splits a mutation error for display: field errors go next to their input,
 * anything else becomes one message above the submit button.
 */
export function formErrors(error: unknown) {
  const fields = fieldErrorsByName(error)
  const form =
    error && Object.keys(fields).length === 0
      ? isApiError(error)
        ? (error.detail ?? error.title)
        : "Something went wrong. Please try again."
      : undefined
  return { fields, form }
}
