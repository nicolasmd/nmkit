/**
 * Every failed API call surfaces as an ApiError.
 *
 * The backend answers errors as RFC 7807 problems (application/problem+json),
 * with two extensions: `errors` (field errors on a 400) and `retryAfterSeconds`
 * (on a 429). A network failure is an ApiError with status 0.
 */

export interface FieldError {
  field: string
  message: string
}

interface ProblemBody {
  title?: string
  detail?: string
  errors?: unknown
  retryAfterSeconds?: unknown
}

export class ApiError extends Error {
  readonly status: number
  readonly title: string
  readonly detail: string | undefined
  readonly fieldErrors: FieldError[]
  readonly retryAfterSeconds: number | undefined

  constructor(init: {
    status: number
    title: string
    detail?: string
    fieldErrors?: FieldError[]
    retryAfterSeconds?: number
  }) {
    super(init.detail ?? init.title)
    this.name = "ApiError"
    this.status = init.status
    this.title = init.title
    this.detail = init.detail
    this.fieldErrors = init.fieldErrors ?? []
    this.retryAfterSeconds = init.retryAfterSeconds
  }

  /** Builds an ApiError from an error response and its parsed body (if any). */
  static fromResponse(response: Response, body: unknown): ApiError {
    const problem: ProblemBody = isObject(body) ? body : {}

    return new ApiError({
      status: response.status,
      title: problem.title ?? (response.statusText || `HTTP ${response.status}`),
      detail: problem.detail,
      fieldErrors: parseFieldErrors(problem.errors),
      retryAfterSeconds: parseRetryAfter(problem.retryAfterSeconds, response),
    })
  }

  static network(cause: unknown): ApiError {
    const error = new ApiError({
      status: 0,
      title: "Network error",
      detail: "The server could not be reached. Check your connection and try again.",
    })
    error.cause = cause
    return error
  }
}

export function isApiError(error: unknown): error is ApiError {
  return error instanceof ApiError
}

/** Field errors keyed by field name, ready to display next to form inputs. */
export function fieldErrorsByName(error: unknown): Record<string, string[]> {
  if (!isApiError(error)) return {}

  const byName: Record<string, string[]> = {}
  for (const { field, message } of error.fieldErrors) {
    ;(byName[field] ??= []).push(message)
  }
  return byName
}

function isObject(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null
}

function parseFieldErrors(value: unknown): FieldError[] {
  if (!Array.isArray(value)) return []

  return value.flatMap((item) =>
    isObject(item) && typeof item.field === "string" && typeof item.message === "string"
      ? [{ field: item.field, message: item.message }]
      : [],
  )
}

function parseRetryAfter(value: unknown, response: Response): number | undefined {
  if (typeof value === "number") return value

  const header = Number(response.headers.get("Retry-After"))
  return Number.isFinite(header) && header > 0 ? header : undefined
}
