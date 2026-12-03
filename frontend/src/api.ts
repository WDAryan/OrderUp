interface ApiErrorBody {
  message?: string
  fields?: Record<string, string>
}

export class ApiError extends Error {
  readonly status: number
  readonly fields?: Record<string, string>

  constructor(message: string, status: number, fields?: Record<string, string>) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fields = fields
  }
}

const apiBaseUrl =
  import.meta.env.VITE_API_BASE_URL ?? (import.meta.env.DEV ? '' : 'http://localhost:8080')
const requestTimeoutMs = 15_000

export async function apiRequest<T>(
  path: string,
  init: RequestInit = {},
): Promise<T> {
  const headers = new Headers(init.headers)
  headers.set('Accept', 'application/json')
  if (init.body !== undefined) headers.set('Content-Type', 'application/json')

  const token = sessionStorage.getItem('smartcanteen-token')
  if (token) headers.set('Authorization', `Bearer ${token}`)

  const response = await fetch(`${apiBaseUrl}${path}`, {
    ...init,
    headers,
    signal: init.signal ?? AbortSignal.timeout(requestTimeoutMs),
  })
  if (response.status === 204) return undefined as T

  const responseText = await response.text()
  let responseBody: unknown
  if (responseText) {
    try {
      responseBody = JSON.parse(responseText) as unknown
    } catch {
      responseBody = { message: responseText }
    }
  }

  if (!response.ok) {
    if (response.status === 401 && token) {
      sessionStorage.removeItem('smartcanteen-token')
      sessionStorage.removeItem('smartcanteen-user')
      window.dispatchEvent(new Event('smartcanteen:unauthorized'))
    }
    const body = responseBody as ApiErrorBody | undefined
    throw new ApiError(
      body?.message ?? `Request failed with status ${response.status}.`,
      response.status,
      body?.fields,
    )
  }

  return responseBody as T
}

export function jsonBody(value: unknown): string {
  return JSON.stringify(value)
}
