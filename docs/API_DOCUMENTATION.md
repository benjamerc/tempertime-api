# Tempertime API Documentation

| Attribute | Detail |
|---|---|
| Project | Tempertime |
| Author | Benjamín Merchán |
| Repository | https://github.com/benjamerc/tempertime-api |

## Table of contents

- [0. General information](#0-general-information)
  - [0.1 Introduction](#01-introduction)
  - [0.2 Base URL and format](#02-base-url-and-format)
  - [0.3 Authentication](#03-authentication)
  - [0.4 Error format](#04-error-format)
  - [0.5 Pagination](#05-pagination)
  - [0.6 Conventions](#06-conventions)
  - [0.7 Access levels](#07-access-levels)
  - [0.8 Limits](#08-limits)
  - [0.9 Quick start](#09-quick-start)
- [1. Authentication](#1-authentication)
  - [1.1 Register](#11-register)
  - [1.2 Log in](#12-log-in)
  - [1.3 Refresh tokens](#13-refresh-tokens)
  - [1.4 Log out](#14-log-out)
- [2. Users](#2-users)
  - [2.1 Get the profile](#21-get-the-profile)
  - [2.2 Update the profile](#22-update-the-profile)
  - [2.3 Change the password](#23-change-the-password)
  - [2.4 Delete the account](#24-delete-the-account)
  - [2.5 List my events](#25-list-my-events)
- [3. Workspaces](#3-workspaces)
  - [3.1 Create a workspace](#31-create-a-workspace)
  - [3.2 List my workspaces](#32-list-my-workspaces)
  - [3.3 Get a workspace](#33-get-a-workspace)
  - [3.4 Update a workspace](#34-update-a-workspace)
  - [3.5 Archive a workspace](#35-archive-a-workspace)
  - [3.6 Unarchive a workspace](#36-unarchive-a-workspace)
  - [3.7 Delete a workspace](#37-delete-a-workspace)
  - [3.8 Get the invite code](#38-get-the-invite-code)
  - [3.9 Enable the invite code](#39-enable-the-invite-code)
  - [3.10 Disable the invite code](#310-disable-the-invite-code)
  - [3.11 Regenerate the invite code](#311-regenerate-the-invite-code)
  - [3.12 Join a workspace](#312-join-a-workspace)
  - [3.13 List workspace users](#313-list-workspace-users)
  - [3.14 Remove a workspace user](#314-remove-a-workspace-user)
  - [3.15 Leave a workspace](#315-leave-a-workspace)
- [4. Events](#4-events)
  - [4.1 Create an event](#41-create-an-event)
  - [4.2 List events](#42-list-events)
  - [4.3 Get an event](#43-get-an-event)
  - [4.4 Update an event](#44-update-an-event)
  - [4.5 Delete an event](#45-delete-an-event)
  - [4.6 Assign users to an event](#46-assign-users-to-an-event)
  - [4.7 List event users](#47-list-event-users)
  - [4.8 Remove a user from an event](#48-remove-a-user-from-an-event)
- [Appendix A. Data models and enums](#appendix-a-data-models-and-enums)
- [Appendix B. Business rules](#appendix-b-business-rules)
- [Appendix C. Global error table](#appendix-c-global-error-table)
- [Appendix D. End-to-end flow](#appendix-d-end-to-end-flow)

---

## 0. General information

### 0.1 Introduction

Tempertime is a REST backend for collaborative event management. A user creates workspaces, invites other users with an invite code, and creates events in a workspace. An event is either `GLOBAL` (every workspace user takes part) or `SPECIFIC` (only the users the owner assigns). Each user can list the events they take part in, per workspace or across all their workspaces, filtered by day, week or month in their own time zone.

The API has 32 endpoints. The interactive documentation (Swagger UI) is at `/swagger-ui/index.html` and the OpenAPI 3.1 description at `/v3/api-docs`, both public.

### 0.2 Base URL and format

- **Base URL (local):** `http://localhost:8080/api/v1`. It includes the API version. The port is Spring Boot's default, because the application configures no port. All endpoint paths in this document are relative to the base URL, for example `/auth/login`.
- **`$BASE_URL` in `curl` examples:** it stands for the base URL. Set it once with `export BASE_URL=http://localhost:8080/api/v1`. For another environment, this value is the only thing to change.
- **Production:** the API is also deployed at `https://tempertime-api.onrender.com/api/v1`. To use it, set `export BASE_URL=https://tempertime-api.onrender.com/api/v1`.
- **Versioning:** the API version is the `/v1` segment of the base URL. There is no version header.
- **Content types:** request and response bodies are JSON (`application/json`).
- **Successful responses with no body (status only, `204 No Content`):**
  - `POST /auth/logout`
  - `PATCH /users/me/password`
  - `DELETE /users/me`
  - `PATCH /workspaces/{workspaceId}/archive`
  - `PATCH /workspaces/{workspaceId}/unarchive`
  - `DELETE /workspaces/{workspaceId}`
  - `DELETE /workspaces/{workspaceId}/users/{userId}`
  - `DELETE /workspaces/{workspaceId}/users/me`
  - `DELETE /workspaces/{workspaceId}/events/{eventId}`
  - `DELETE /workspaces/{workspaceId}/events/{eventId}/users/{userId}`
- **CORS:** browser applications can call the API from the origins in the `ALLOWED_ORIGINS` setting (a comma-separated list, matched as origin patterns). Allowed methods: `GET`, `POST`, `PUT`, `PATCH`, `DELETE` and `OPTIONS`. All request headers are allowed. The browser can read the `Authorization` response header. Credentials (cookies) are not allowed.

### 0.3 Authentication

Tempertime uses two tokens:

- **Access token:** a JWT (JSON Web Token: a signed string). It authenticates requests to protected endpoints. Its lifetime is set by `JWT_EXPIRATION` in milliseconds (`.env.example` uses 30 minutes).
- **Refresh token:** a UUID string. It is used only to get new tokens and to log out. Its lifetime is set by `JWT_REFRESH_EXPIRATION` in milliseconds (`.env.example` uses 30 days). The server stores only its SHA-256 hash.
- **Session:** a session starts with a login and is carried by a refresh token. Each refresh replaces that token with a new one. A user can have several sessions at once, one per login.

Flow:

1. **Register** with `POST /auth/register`.
2. **Log in** with `POST /auth/login`. The response contains both tokens.
3. **Call protected endpoints** with the access token in this header:

   ```
   Authorization: Bearer {access_token}
   ```

4. **Refresh** with `POST /auth/refresh`. Refresh uses rotation: each call revokes the refresh token it receives and returns a new access token and a new refresh token. A revoked refresh token is rejected with `REFRESH_TOKEN_REVOKED`; this does not revoke the user's other refresh tokens.
5. **Log out** with `POST /auth/logout`. It revokes the refresh token it receives. The access token stays valid until it expires.

A protected endpoint rejects the request with `401 Unauthorized` and:

- [`ACCESS_TOKEN_EXPIRED`](#appendix-c-global-error-table) when the access token has expired;
- [`ACCESS_TOKEN_INVALID`](#appendix-c-global-error-table) when the `Authorization` header is missing or does not start with `Bearer `, or when the access token is invalid (bad signature, malformed).

These two errors apply to every endpoint outside `/auth/` and are not repeated in each endpoint's error table. A public endpoint (`/auth/`, Swagger UI and the OpenAPI description) ignores an expired, invalid or malformed access token and behaves as if the `Authorization` header were absent.

The server reads the user's id and role from the access token and does not look the user up when authenticating. If the user has deleted the account, an endpoint that loads the user returns `404 USER_NOT_FOUND` until the token expires.

### 0.4 Error format

Errors return this JSON body:

```json
{
  "code": "VALIDATION_ERROR",
  "message": "Validation failed for the request",
  "path": "/api/v1/auth/login",
  "timestamp": "2026-12-09T19:58:06.997162Z",
  "details": [
    { "field": "password", "message": "Password is required" }
  ]
}
```

| Field | Type | Description |
|---|---|---|
| `code` | string | Error code. See [Appendix C](#appendix-c-global-error-table). |
| `message` | string | Human-readable message. |
| `path` | string | Request path, including the base path `/api/v1`. |
| `timestamp` | string | When the error occurred (UTC). |
| `details` | array | Field errors (`field`, `message`). Filled only for `VALIDATION_ERROR`; otherwise an empty array. |

### 0.5 Pagination

All list endpoints are paginated:

- `GET /users/me/events`
- `GET /workspaces`
- `GET /workspaces/{workspaceId}/users`
- `GET /workspaces/{workspaceId}/events`
- `GET /workspaces/{workspaceId}/events/{eventId}/users`

Query parameters:

| Name | Type | Required | Default | Description |
|---|---|---|---|---|
| `page` | integer | No | `0` | Page number, 0-based. A negative value is treated as `0`. |
| `size` | integer | No | `20` | Page size. A value above `100` (the `application.pagination.max-page-size` setting) is reduced to `100`. |
| `sort` | string | No | Depends on the endpoint | Spring Data format `<field>[,asc\|desc]`. The default of each endpoint is in its section. |

These parameters are not listed in the OpenAPI description (`/v3/api-docs`), because the `Pageable` parameter is hidden there, but the endpoints accept them.

The code does not restrict `sort` to a list of fields. A field that does not exist, or an expression that is not a field (for example `LENGTH(title)`), returns `400 INVALID_REQUEST_PARAMETER` (see [Appendix C](#appendix-c-global-error-table)). A direction other than `asc` or `desc` is read as a field name, so it returns the same error.

Response structure:

| Field | Type | Description |
|---|---|---|
| `content` | array | Items of this page. |
| `currentPage` | integer | Page number, 0-based. |
| `pageSize` | integer | Page size used. |
| `totalElements` | integer | Number of items in the whole listing. |
| `totalPages` | integer | Number of pages in the whole listing. |
| `last` | boolean | Whether this is the last page. |

```json
{
  "content": [],
  "currentPage": 0,
  "pageSize": 20,
  "totalElements": 0,
  "totalPages": 0,
  "last": true
}
```

### 0.6 Conventions

- **Date and time in responses:** timestamps are ISO-8601 strings in UTC, for example `2026-12-09T19:58:06.997162Z`. The client applies the offset it wants for display.
- **Event date in requests:** `eventDate` must use exactly the format `yyyy-MM-dd'T'HH:mm±HH:mm`, for example `2026-12-20T18:30-03:00`. Seconds and the `Z` suffix are not accepted. The server stores it as an absolute point in time (UTC).
- **Dates in query parameters:** `date` uses `yyyy-MM-dd`. `timeZone` is an IANA time zone ID, for example `America/Argentina/Buenos_Aires`.
- **IDs:** numeric (`Long`). A non-numeric path ID returns `400 INVALID_REQUEST_PARAMETER`.
- **Text normalization:** names, titles and descriptions are trimmed. Emails are trimmed and lowercased.
- **Colors:** hexadecimal, `#RGB` or `#RRGGBB` (case-insensitive). When a color is omitted on creation, the server picks one of `#1ABC9C`, `#2ECC71`, `#3498DB`, `#9B59B6`, `#E67E22`, `#E74C3C`, `#F1C40F` at random.
- **Partial updates (`PATCH`):** a field that is `null` is left unchanged. Length rules are checked first, so a value shorter than the minimum (including an empty string) returns `400 VALIDATION_ERROR`; a value that passes them but contains only whitespace is ignored. A field cannot be cleared.
- **HTTP methods:** `GET` reads, `POST` creates or runs an action (log in, join), `PATCH` updates a resource or changes its state (archive, enable), `DELETE` deletes or removes.

### 0.7 Access levels

- **Public:** every endpoint under `/auth/`, plus Swagger UI and the OpenAPI description. These need no access token.
- **Authenticated:** every other endpoint. These need an access token with role `USER` (the only user role).

Inside a workspace, a user has one of two roles:

| Workspace role | How it is obtained | Can |
|---|---|---|
| `OWNER` | Creating the workspace | Everything a member can except leaving the workspace, plus: update, archive, unarchive and delete the workspace; manage the invite code; remove users; create, update and delete events; assign and remove event users. |
| `MEMBER` | Joining with the invite code | Read the workspace and its user list; leave the workspace; read the events they are assigned to and their users. |

Each workspace has exactly one owner, its creator. Ownership cannot be transferred.

Common access errors of workspace endpoints, listed in each endpoint's error table:

| Status | Code | When it occurs |
|---|---|---|
| 404 | `WORKSPACE_NOT_FOUND` | No workspace has this ID. |
| 403 | `WORKSPACE_ACCESS_DENIED` | The caller is not a user of the workspace. |
| 403 | `WORKSPACE_ROLE_DENIED` | The endpoint is owner-only and the caller is a member. |

### 0.8 Limits

| Limit | Value | Setting | Applies to |
|---|---|---|---|
| Users per workspace | 50 | `application.workspaces.constraints.max-users` | `POST /workspaces/join` |
| Events per workspace | 100 | `application.workspaces.constraints.max-events` | `POST /workspaces/{workspaceId}/events` |
| How far ahead an event can be | 12 months | `application.events.constraints.max-months-ahead` | Creating and updating an event |
| Page size | 100 | `application.pagination.max-page-size` | All list endpoints |

Field validation rules are in each endpoint's request body table.

### 0.9 Quick start

1. Register:

   ```bash
   curl -X POST $BASE_URL/auth/register \
     -H "Content-Type: application/json" \
     -d '{"email": "john.doe@example.com", "firstName": "John", "lastName": "Doe", "password": "S3curePassw0rd"}'
   ```

2. Log in and copy `accessToken` from the response:

   ```bash
   curl -X POST $BASE_URL/auth/login \
     -H "Content-Type: application/json" \
     -d '{"email": "john.doe@example.com", "password": "S3curePassw0rd"}'
   ```

3. Make the first authenticated call:

   ```bash
   curl -X GET $BASE_URL/users/me \
     -H "Authorization: Bearer {access_token}"
   ```

---

## 1. Authentication

### 1.1 Register

| Attribute | Detail |
|---|---|
| URL | `/auth/register` |
| Method | `POST` |
| Description | Creates a user account. |
| Access | Public |
| Headers | `Content-Type: application/json` |

#### Request body

| Field | Type | Required | Validation | Example |
|---|---|---|---|---|
| `email` | string | Yes | Not blank; well-formed email; at most 255 characters | `"john.doe@example.com"` |
| `firstName` | string | Yes | Not blank; 2 to 100 characters | `"John"` |
| `lastName` | string | Yes | Not blank; 2 to 100 characters | `"Doe"` |
| `password` | string | Yes | Not blank; 8 to 255 characters; at least one uppercase letter, one lowercase letter and one digit; no whitespace | `"S3curePassw0rd"` |

```json
{
  "email": "john.doe@example.com",
  "firstName": "John",
  "lastName": "Doe",
  "password": "S3curePassw0rd"
}
```

#### Response `201 Created`

```json
{
  "email": "john.doe@example.com"
}
```

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 400 | `VALIDATION_ERROR` | A field breaks a rule of the Validation column (except the password's character rules). |
| 400 | `INVALID_PASSWORD_FORMAT` | `password` lacks an uppercase letter, a lowercase letter or a digit, or contains whitespace. |
| 409 | `EMAIL_ALREADY_EXISTS` | An account with this email already exists. |

#### curl example

```bash
curl -X POST $BASE_URL/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email": "john.doe@example.com", "firstName": "John", "lastName": "Doe", "password": "S3curePassw0rd"}'
```

#### Notes

- The email is trimmed and lowercased before it is checked and stored, so `John.Doe@Example.com` and `john.doe@example.com` are the same account. The response returns the stored (normalized) email.
- First and last names are trimmed. The password is stored as a BCrypt hash.
- The email check runs before the password's character rules, so an existing email returns `EMAIL_ALREADY_EXISTS` even if the password is weak.

### 1.2 Log in

| Attribute | Detail |
|---|---|
| URL | `/auth/login` |
| Method | `POST` |
| Description | Authenticates a user by email and password and returns a new access token and a new refresh token. |
| Access | Public |
| Headers | `Content-Type: application/json` |

#### Request body

| Field | Type | Required | Validation | Example |
|---|---|---|---|---|
| `email` | string | Yes | Not blank; well-formed email; at most 255 characters | `"john.doe@example.com"` |
| `password` | string | Yes | Not blank; at most 255 characters | `"S3curePassw0rd"` |

#### Response `200 OK`

```json
{
  "accessToken": "eyJhbGciOi...",
  "refreshToken": "3f1c2b7e-8d4a-4c1e-9b6f-2a1d0e9b7c34"
}
```

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 400 | `VALIDATION_ERROR` | `email` or `password` breaks a rule of the Validation column. |
| 401 | `BAD_CREDENTIALS` | No account has this email, or the password is wrong. |

#### curl example

```bash
curl -X POST $BASE_URL/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "john.doe@example.com", "password": "S3curePassw0rd"}'
```

#### Notes

- The email is trimmed and lowercased before the lookup, so the login works whatever the case used.

### 1.3 Refresh tokens

| Attribute | Detail |
|---|---|
| URL | `/auth/refresh` |
| Method | `POST` |
| Description | Revokes the given refresh token and returns a new access token and a new refresh token. |
| Access | Public |
| Headers | `Content-Type: application/json` |

#### Request body

| Field | Type | Required | Validation | Example |
|---|---|---|---|---|
| `refreshToken` | string (UUID) | Yes | Not null; a UUID | `"3f1c2b7e-8d4a-4c1e-9b6f-2a1d0e9b7c34"` |

#### Response `200 OK`

Same body as [1.2](#12-log-in).

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 400 | `VALIDATION_ERROR` | `refreshToken` is missing or `null`. |
| 400 | `INVALID_REQUEST_BODY` | `refreshToken` is not a UUID, or the JSON is malformed. |
| 401 | `REFRESH_TOKEN_NOT_FOUND` | The refresh token does not exist. |
| 403 | `REFRESH_TOKEN_REVOKED` | The refresh token was already revoked (by a refresh, a logout or a password change). |
| 401 | `REFRESH_TOKEN_EXPIRED` | The refresh token has expired. |

#### curl example

```bash
curl -X POST $BASE_URL/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken": "{refresh_token}"}'
```

### 1.4 Log out

| Attribute | Detail |
|---|---|
| URL | `/auth/logout` |
| Method | `POST` |
| Description | Revokes the given refresh token. |
| Access | Public |
| Headers | `Content-Type: application/json` |

#### Request body

Same as [1.3](#13-refresh-tokens).

#### Response `204 No Content`

No response body.

#### Errors

Same as [1.3](#13-refresh-tokens).

#### curl example

```bash
curl -X POST $BASE_URL/auth/logout \
  -H "Content-Type: application/json" \
  -d '{"refreshToken": "{refresh_token}"}'
```

#### Notes

- Logging out with a token that is already revoked returns `REFRESH_TOKEN_REVOKED`.
- The access token is not revoked. It stays valid until it expires.

---

## 2. Users

### 2.1 Get the profile

| Attribute | Detail |
|---|---|
| URL | `/users/me` |
| Method | `GET` |
| Description | Returns the authenticated user's profile. |
| Access | Authenticated |
| Headers | `Authorization: Bearer {access_token}` |

#### Response `200 OK`

```json
{
  "id": 1,
  "email": "john.doe@example.com",
  "firstName": "John",
  "lastName": "Doe",
  "createdAt": "2026-12-09T19:58:06.997162Z"
}
```

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 404 | `USER_NOT_FOUND` | The user of the access token no longer exists. |

#### curl example

```bash
curl -X GET $BASE_URL/users/me \
  -H "Authorization: Bearer {access_token}"
```

### 2.2 Update the profile

| Attribute | Detail |
|---|---|
| URL | `/users/me` |
| Method | `PATCH` |
| Description | Updates the first and/or last name. |
| Access | Authenticated |
| Headers | `Authorization: Bearer {access_token}`, `Content-Type: application/json` |

#### Request body

| Field | Type | Required | Validation | Example |
|---|---|---|---|---|
| `firstName` | string | No | 2 to 100 characters | `"Johnny"` |
| `lastName` | string | No | 2 to 100 characters | `"Doe"` |

#### Response `200 OK`

Same body as [2.1](#21-get-the-profile), with the new values.

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 400 | `VALIDATION_ERROR` | A field breaks a rule of the Validation column. |
| 404 | `USER_NOT_FOUND` | The user of the access token no longer exists. |

#### curl example

```bash
curl -X PATCH $BASE_URL/users/me \
  -H "Authorization: Bearer {access_token}" \
  -H "Content-Type: application/json" \
  -d '{"firstName": "Johnny"}'
```

#### Notes

- The email cannot be changed.

### 2.3 Change the password

| Attribute | Detail |
|---|---|
| URL | `/users/me/password` |
| Method | `PATCH` |
| Description | Changes the password and revokes all the user's refresh tokens. |
| Access | Authenticated |
| Headers | `Authorization: Bearer {access_token}`, `Content-Type: application/json` |

#### Request body

| Field | Type | Required | Validation | Example |
|---|---|---|---|---|
| `currentPassword` | string | Yes | Not blank; at most 255 characters | `"S3curePassw0rd"` |
| `newPassword` | string | Yes | Not blank; 8 to 255 characters; at least one uppercase letter, one lowercase letter and one digit; no whitespace | `"N3wSecurePassw0rd"` |

#### Response `204 No Content`

No response body.

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 400 | `VALIDATION_ERROR` | A field breaks a rule of the Validation column (except the password's character rules). |
| 403 | `INVALID_PASSWORD` | `currentPassword` is wrong. |
| 400 | `INVALID_PASSWORD_FORMAT` | `newPassword` breaks the character rules. |
| 404 | `USER_NOT_FOUND` | The user of the access token no longer exists. |

#### curl example

```bash
curl -X PATCH $BASE_URL/users/me/password \
  -H "Authorization: Bearer {access_token}" \
  -H "Content-Type: application/json" \
  -d '{"currentPassword": "S3curePassw0rd", "newPassword": "N3wSecurePassw0rd"}'
```

#### Notes

- Every session must log in again: all refresh tokens are revoked. Access tokens already issued stay valid until they expire.

### 2.4 Delete the account

| Attribute | Detail |
|---|---|
| URL | `/users/me` |
| Method | `DELETE` |
| Description | Deletes the account after confirming the current password. |
| Access | Authenticated |
| Headers | `Authorization: Bearer {access_token}`, `Content-Type: application/json` |

#### Request body

| Field | Type | Required | Validation | Example |
|---|---|---|---|---|
| `currentPassword` | string | Yes | Not blank; at most 255 characters | `"S3curePassw0rd"` |

#### Response `204 No Content`

No response body.

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 400 | `VALIDATION_ERROR` | `currentPassword` breaks a rule of the Validation column. |
| 409 | `WORKSPACE_OWNER_RESTRICTION` | The user owns at least one workspace. Checked before the password. |
| 403 | `INVALID_PASSWORD` | `currentPassword` is wrong. |
| 404 | `USER_NOT_FOUND` | The user of the access token no longer exists. |

#### curl example

```bash
curl -X DELETE $BASE_URL/users/me \
  -H "Authorization: Bearer {access_token}" \
  -H "Content-Type: application/json" \
  -d '{"currentPassword": "S3curePassw0rd"}'
```

#### Notes

- The owner must first delete every workspace they own (see [3.7](#37-delete-a-workspace)).
- Deleting the account removes the user's event assignments, workspace memberships and refresh tokens.

### 2.5 List my events

| Attribute | Detail |
|---|---|
| URL | `/users/me/events` |
| Method | `GET` |
| Description | Lists the events the user is assigned to, across all their workspaces, in a time period. |
| Access | Authenticated |
| Headers | `Authorization: Bearer {access_token}` |

#### Query params

| Name | Type | Required | Default | Description |
|---|---|---|---|---|
| `period` | string | No | `MONTH` | `DAY`, `WEEK`, `MONTH` or `ALL` (case-insensitive). See [Appendix B](#b4-event-periods). |
| `timeZone` | string | When `period` is not `ALL` | — | IANA time zone used to compute the period. |
| `date` | string | No | Today in `timeZone` | Any date inside the wanted period, `yyyy-MM-dd`. Ignored with `ALL`. |
| `page`, `size`, `sort` | — | No | `0`, `20`, `eventDate,asc` | See [0.5](#05-pagination). |

#### Response `200 OK`

A page (see [0.5](#05-pagination)) of:

```json
{
  "id": 10,
  "title": "Team dinner",
  "eventDate": "2026-12-20T21:30:00Z",
  "color": "#3498DB",
  "workspaceId": 1,
  "workspaceName": "Family",
  "workspaceColor": "#2ECC71"
}
```

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 400 | `TIME_ZONE_MISSING` | `period` is `DAY`, `WEEK` or `MONTH` and `timeZone` is missing. |
| 400 | `INVALID_TIME_ZONE` | `timeZone` is not a valid zone ID. |
| 400 | `INVALID_EVENT_PERIOD` | `period` is not one of the four values. |
| 400 | `INVALID_REQUEST_PARAMETER` | `date` is not a `yyyy-MM-dd` date. |

#### curl example

```bash
curl -X GET "$BASE_URL/users/me/events?period=WEEK&timeZone=America/Argentina/Buenos_Aires&date=2026-12-14" \
  -H "Authorization: Bearer {access_token}"
```

#### Notes

- `timeZone` is not listed in the OpenAPI description (`/v3/api-docs`), but the endpoint accepts it and requires it for `DAY`, `WEEK` and `MONTH`.
- Events of archived workspaces are included.

---

## 3. Workspaces

### 3.1 Create a workspace

| Attribute | Detail |
|---|---|
| URL | `/workspaces` |
| Method | `POST` |
| Description | Creates a workspace, makes the caller its owner and generates its invite code. |
| Access | Authenticated |
| Headers | `Authorization: Bearer {access_token}`, `Content-Type: application/json` |

#### Request body

| Field | Type | Required | Validation | Example |
|---|---|---|---|---|
| `name` | string | Yes | Not blank; 2 to 100 characters | `"Family"` |
| `color` | string | No | 4 to 7 characters; `#RGB` or `#RRGGBB` | `"#2ECC71"` |

#### Response `201 Created`

```json
{
  "id": 1,
  "name": "Family",
  "inviteCode": "K7Q2M9XZ4B1T"
}
```

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 400 | `VALIDATION_ERROR` | A field breaks a length rule. |
| 400 | `INVALID_COLOR_FORMAT` | `color` is not `#RGB` or `#RRGGBB`. |
| 404 | `USER_NOT_FOUND` | The user of the access token no longer exists. |

#### curl example

```bash
curl -X POST $BASE_URL/workspaces \
  -H "Authorization: Bearer {access_token}" \
  -H "Content-Type: application/json" \
  -d '{"name": "Family", "color": "#2ECC71"}'
```

#### Notes

- Without `color`, the server picks a random one (see [0.6](#06-conventions)).
- The invite code starts enabled. The owner can read it again later with [3.8](#38-get-the-invite-code).

### 3.2 List my workspaces

| Attribute | Detail |
|---|---|
| URL | `/workspaces` |
| Method | `GET` |
| Description | Lists the workspaces the user belongs to, with their role in each. |
| Access | Authenticated |
| Headers | `Authorization: Bearer {access_token}` |

#### Query params

| Name | Type | Required | Default | Description |
|---|---|---|---|---|
| `role` | string | No | — | `OWNER` or `MEMBER`: only workspaces where the user has this role. |
| `archived` | boolean | No | — | Only archived (`true`) or active (`false`) workspaces. |
| `page`, `size`, `sort` | — | No | `0`, `20`, `workspace.name,asc` | See [0.5](#05-pagination). |

#### Response `200 OK`

A page of:

```json
{
  "id": 1,
  "name": "Family",
  "color": "#2ECC71",
  "userRole": "OWNER",
  "archived": false
}
```

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 400 | `INVALID_REQUEST_PARAMETER` | `role` or `archived` has an invalid value. |

#### curl example

```bash
curl -X GET "$BASE_URL/workspaces?role=OWNER&archived=false" \
  -H "Authorization: Bearer {access_token}"
```

### 3.3 Get a workspace

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}` |
| Method | `GET` |
| Description | Returns a workspace and the caller's role in it. |
| Access | Authenticated, workspace user |
| Headers | `Authorization: Bearer {access_token}` |

#### Response `200 OK`

```json
{
  "id": 1,
  "name": "Family",
  "color": "#2ECC71",
  "userRole": "MEMBER",
  "createdAt": "2026-12-09T19:58:06.997162Z",
  "archived": false
}
```

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 404 | `WORKSPACE_NOT_FOUND` | No workspace has this ID. |
| 403 | `WORKSPACE_ACCESS_DENIED` | The caller is not a user of the workspace. |

#### curl example

```bash
curl -X GET $BASE_URL/workspaces/1 \
  -H "Authorization: Bearer {access_token}"
```

### 3.4 Update a workspace

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}` |
| Method | `PATCH` |
| Description | Updates the name and/or color. |
| Access | Authenticated, workspace owner |
| Headers | `Authorization: Bearer {access_token}`, `Content-Type: application/json` |

#### Request body

| Field | Type | Required | Validation | Example |
|---|---|---|---|---|
| `name` | string | No | 2 to 100 characters | `"Family 2027"` |
| `color` | string | No | 4 to 7 characters; `#RGB` or `#RRGGBB` | `"#E67E22"` |

#### Response `200 OK`

```json
{
  "id": 1,
  "name": "Family 2027",
  "color": "#E67E22",
  "createdAt": "2026-12-09T19:58:06.997162Z",
  "archived": false
}
```

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 400 | `VALIDATION_ERROR` | A field breaks a length rule. |
| 400 | `INVALID_COLOR_FORMAT` | `color` is not `#RGB` or `#RRGGBB`. Checked before access. |
| 404 | `WORKSPACE_NOT_FOUND` | No workspace has this ID. |
| 403 | `WORKSPACE_ACCESS_DENIED` | The caller is not a user of the workspace. |
| 403 | `WORKSPACE_ROLE_DENIED` | The caller is not the owner. |

#### curl example

```bash
curl -X PATCH $BASE_URL/workspaces/1 \
  -H "Authorization: Bearer {access_token}" \
  -H "Content-Type: application/json" \
  -d '{"name": "Family 2027"}'
```

### 3.5 Archive a workspace

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/archive` |
| Method | `PATCH` |
| Description | Marks the workspace as archived. |
| Access | Authenticated, workspace owner |
| Headers | `Authorization: Bearer {access_token}` |

#### Response `204 No Content`

No response body.

#### Errors

The common access errors of [0.7](#07-access-levels): `WORKSPACE_NOT_FOUND`, `WORKSPACE_ACCESS_DENIED`, `WORKSPACE_ROLE_DENIED`.

#### curl example

```bash
curl -X PATCH $BASE_URL/workspaces/1/archive \
  -H "Authorization: Bearer {access_token}"
```

#### Notes

- Archiving an archived workspace succeeds and changes nothing.
- Archiving is required before deletion. It does not block other operations: the code checks the flag only when deleting the workspace and when filtering [3.2](#32-list-my-workspaces).

### 3.6 Unarchive a workspace

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/unarchive` |
| Method | `PATCH` |
| Description | Marks the workspace as not archived. |
| Access | Authenticated, workspace owner |
| Headers | `Authorization: Bearer {access_token}` |

#### Response `204 No Content`

No response body.

#### Errors

Same as [3.5](#35-archive-a-workspace).

#### curl example

```bash
curl -X PATCH $BASE_URL/workspaces/1/unarchive \
  -H "Authorization: Bearer {access_token}"
```

### 3.7 Delete a workspace

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}` |
| Method | `DELETE` |
| Description | Deletes an archived workspace with its events, memberships and invite code. |
| Access | Authenticated, workspace owner |
| Headers | `Authorization: Bearer {access_token}` |

#### Response `204 No Content`

No response body.

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 404 | `WORKSPACE_NOT_FOUND` | No workspace has this ID. |
| 403 | `WORKSPACE_ACCESS_DENIED` | The caller is not a user of the workspace. |
| 403 | `WORKSPACE_ROLE_DENIED` | The caller is not the owner. |
| 409 | `WORKSPACE_NOT_ARCHIVED` | The workspace is not archived. |

#### curl example

```bash
curl -X DELETE $BASE_URL/workspaces/1 \
  -H "Authorization: Bearer {access_token}"
```

### 3.8 Get the invite code

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/invite-code` |
| Method | `GET` |
| Description | Returns the current invite code and its status. |
| Access | Authenticated, workspace owner |
| Headers | `Authorization: Bearer {access_token}` |

#### Response `200 OK`

```json
{
  "inviteCode": "K7Q2M9XZ4B1T",
  "inviteEnabled": true,
  "createdAt": "2026-12-09T19:58:06.997162Z",
  "lastRegeneratedAt": null
}
```

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 404 | `WORKSPACE_NOT_FOUND` | No workspace has this ID. |
| 403 | `WORKSPACE_ACCESS_DENIED` | The caller is not a user of the workspace. |
| 403 | `WORKSPACE_ROLE_DENIED` | The caller is not the owner. |
| 404 | `WORKSPACE_INVITE_CODE_NOT_FOUND` | The workspace has no invite code. |
| 500 | `INTERNAL_ERROR` | The stored code cannot be decrypted (for example, `WORKSPACE_INVITE_CODE_SECRET_KEY` changed). |

#### curl example

```bash
curl -X GET $BASE_URL/workspaces/1/invite-code \
  -H "Authorization: Bearer {access_token}"
```

#### Notes

- `lastRegeneratedAt` is `null` until the code is regenerated for the first time.

### 3.9 Enable the invite code

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/invite-code/enable` |
| Method | `PATCH` |
| Description | Allows joining with the invite code. |
| Access | Authenticated, workspace owner |
| Headers | `Authorization: Bearer {access_token}` |

#### Response `200 OK`

```json
{
  "inviteEnabled": true
}
```

#### Errors

The common access errors of [0.7](#07-access-levels), plus `404 WORKSPACE_INVITE_CODE_NOT_FOUND`.

#### curl example

```bash
curl -X PATCH $BASE_URL/workspaces/1/invite-code/enable \
  -H "Authorization: Bearer {access_token}"
```

### 3.10 Disable the invite code

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/invite-code/disable` |
| Method | `PATCH` |
| Description | Blocks joining with the invite code. The code is kept. |
| Access | Authenticated, workspace owner |
| Headers | `Authorization: Bearer {access_token}` |

#### Response `200 OK`

```json
{
  "inviteEnabled": false
}
```

#### Errors

Same as [3.9](#39-enable-the-invite-code).

#### curl example

```bash
curl -X PATCH $BASE_URL/workspaces/1/invite-code/disable \
  -H "Authorization: Bearer {access_token}"
```

### 3.11 Regenerate the invite code

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/invite-code/regenerate` |
| Method | `PATCH` |
| Description | Replaces the invite code with a new one. The old code stops working. |
| Access | Authenticated, workspace owner |
| Headers | `Authorization: Bearer {access_token}` |

#### Response `200 OK`

Same body as [3.8](#38-get-the-invite-code), with the new code and `lastRegeneratedAt` set.

#### Errors

Same as [3.9](#39-enable-the-invite-code).

#### curl example

```bash
curl -X PATCH $BASE_URL/workspaces/1/invite-code/regenerate \
  -H "Authorization: Bearer {access_token}"
```

#### Notes

- Regenerating does not change whether the code is enabled.

### 3.12 Join a workspace

| Attribute | Detail |
|---|---|
| URL | `/workspaces/join` |
| Method | `POST` |
| Description | Joins the workspace of an invite code as a `MEMBER`. |
| Access | Authenticated |
| Headers | `Authorization: Bearer {access_token}`, `Content-Type: application/json` |

#### Request body

| Field | Type | Required | Validation | Example |
|---|---|---|---|---|
| `inviteCode` | string | Yes | Not blank; exactly 12 characters | `"K7Q2M9XZ4B1T"` |

#### Response `201 Created`

```json
{
  "workspaceId": 1,
  "userId": 2,
  "role": "MEMBER"
}
```

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 400 | `VALIDATION_ERROR` | `inviteCode` is blank or not 12 characters long. |
| 400 | `INVALID_WORKSPACE_INVITE_CODE` | No workspace has this code. |
| 409 | `WORKSPACE_INVITE_CODE_DISABLED` | The code is disabled. |
| 404 | `USER_NOT_FOUND` | The user of the access token no longer exists. |
| 409 | `USER_ALREADY_IN_WORKSPACE` | The caller already belongs to the workspace. |
| 409 | `WORKSPACE_CAPACITY_EXCEEDED` | The workspace already has 50 users. |

#### curl example

```bash
curl -X POST $BASE_URL/workspaces/join \
  -H "Authorization: Bearer {access_token}" \
  -H "Content-Type: application/json" \
  -d '{"inviteCode": "K7Q2M9XZ4B1T"}'
```

#### Notes

- The code is case-insensitive: it is uppercased before the lookup.
- The new member is assigned to every `GLOBAL` event of the workspace.

### 3.13 List workspace users

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/users` |
| Method | `GET` |
| Description | Lists the users of a workspace with their roles. |
| Access | Authenticated, workspace user |
| Headers | `Authorization: Bearer {access_token}` |

#### Query params

| Name | Type | Required | Default | Description |
|---|---|---|---|---|
| `page`, `size`, `sort` | — | No | `0`, `20`, `user.firstName,asc` | See [0.5](#05-pagination). |

#### Response `200 OK`

A page of:

```json
{
  "id": 2,
  "firstName": "Jane",
  "lastName": "Doe",
  "role": "MEMBER"
}
```

`id` is the user's ID.

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 404 | `WORKSPACE_NOT_FOUND` | No workspace has this ID. |
| 403 | `WORKSPACE_ACCESS_DENIED` | The caller is not a user of the workspace. |

#### curl example

```bash
curl -X GET $BASE_URL/workspaces/1/users \
  -H "Authorization: Bearer {access_token}"
```

### 3.14 Remove a workspace user

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/users/{userId}` |
| Method | `DELETE` |
| Description | Removes a member from the workspace and from its events. |
| Access | Authenticated, workspace owner |
| Headers | `Authorization: Bearer {access_token}` |

#### Response `204 No Content`

No response body.

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 404 | `WORKSPACE_NOT_FOUND` | No workspace has this ID. |
| 403 | `WORKSPACE_ACCESS_DENIED` | The caller is not a user of the workspace. |
| 403 | `WORKSPACE_ROLE_DENIED` | The caller is not the owner. |
| 404 | `WORKSPACE_USER_NOT_FOUND` | The target user does not belong to the workspace. |
| 403 | `WORKSPACE_OPERATION_NOT_ALLOWED` | The target user is the owner. |

#### curl example

```bash
curl -X DELETE $BASE_URL/workspaces/1/users/2 \
  -H "Authorization: Bearer {access_token}"
```

### 3.15 Leave a workspace

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/users/me` |
| Method | `DELETE` |
| Description | Removes the caller from the workspace and from its events. |
| Access | Authenticated, workspace member |
| Headers | `Authorization: Bearer {access_token}` |

#### Response `204 No Content`

No response body.

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 404 | `WORKSPACE_NOT_FOUND` | No workspace has this ID. |
| 403 | `WORKSPACE_ACCESS_DENIED` | The caller is not a user of the workspace. |
| 403 | `WORKSPACE_OPERATION_NOT_ALLOWED` | The caller is the owner. The owner cannot leave. |

#### curl example

```bash
curl -X DELETE $BASE_URL/workspaces/1/users/me \
  -H "Authorization: Bearer {access_token}"
```

---

## 4. Events

All event endpoints are under `/workspaces/{workspaceId}/events`. An event ID that does not belong to the given workspace returns `404 EVENT_NOT_FOUND`.

### 4.1 Create an event

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/events` |
| Method | `POST` |
| Description | Creates an event in the workspace. |
| Access | Authenticated, workspace owner |
| Headers | `Authorization: Bearer {access_token}`, `Content-Type: application/json` |

#### Request body

| Field | Type | Required | Validation | Example |
|---|---|---|---|---|
| `title` | string | Yes | Not blank; 3 to 150 characters | `"Team dinner"` |
| `eventDate` | string | Yes | Format `yyyy-MM-dd'T'HH:mm±HH:mm`; a real calendar date; present or future; at most 12 months ahead | `"2026-12-20T18:30-03:00"` |
| `description` | string | No | At most 500 characters | `"Bring dessert"` |
| `scope` | string | Yes | `GLOBAL` or `SPECIFIC` | `"GLOBAL"` |
| `color` | string | No | 4 to 7 characters; `#RGB` or `#RRGGBB` | `"#3498DB"` |

```json
{
  "title": "Team dinner",
  "eventDate": "2026-12-20T18:30-03:00",
  "description": "Bring dessert",
  "scope": "GLOBAL",
  "color": "#3498DB"
}
```

#### Response `201 Created`

```json
{
  "id": 10,
  "title": "Team dinner",
  "eventDate": "2026-12-20T21:30:00Z",
  "createdAt": "2026-12-09T19:58:06.997162Z"
}
```

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 400 | `VALIDATION_ERROR` | A field breaks a rule of the Validation column (required, length, present or future). |
| 400 | `INVALID_EVENT_DATE_FORMAT` | `eventDate` does not match the format. |
| 400 | `INVALID_EVENT_DATE_VALUE` | `eventDate` matches the format but is not a real date, for example `2026-02-30T10:00+00:00`. |
| 400 | `INVALID_EVENT_SCOPE` | `scope` is not `GLOBAL` or `SPECIFIC`. |
| 404 | `WORKSPACE_NOT_FOUND` | No workspace has this ID. |
| 403 | `WORKSPACE_ACCESS_DENIED` | The caller is not a user of the workspace. |
| 403 | `WORKSPACE_ROLE_DENIED` | The caller is not the owner. |
| 409 | `WORKSPACE_EVENT_LIMIT_EXCEEDED` | The workspace already has 100 events. |
| 400 | `EVENT_DATE_LIMIT_EXCEEDED` | `eventDate` is more than 12 months ahead. |
| 400 | `INVALID_COLOR_FORMAT` | `color` is not `#RGB` or `#RRGGBB`. |

#### curl example

```bash
curl -X POST $BASE_URL/workspaces/1/events \
  -H "Authorization: Bearer {access_token}" \
  -H "Content-Type: application/json" \
  -d '{"title": "Team dinner", "eventDate": "2026-12-20T18:30-03:00", "scope": "GLOBAL"}'
```

#### Notes

- A `GLOBAL` event is assigned to every current user of the workspace. A `SPECIFIC` event is assigned only to the owner who creates it; more users are added with [4.6](#46-assign-users-to-an-event).
- `scope` is case-sensitive and cannot be changed later.

### 4.2 List events

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/events` |
| Method | `GET` |
| Description | Lists the workspace events the caller is assigned to, in a time period. |
| Access | Authenticated, workspace user |
| Headers | `Authorization: Bearer {access_token}` |

#### Query params

| Name | Type | Required | Default | Description |
|---|---|---|---|---|
| `period` | string | No | `MONTH` | `DAY`, `WEEK`, `MONTH` or `ALL` (case-insensitive). See [Appendix B](#b4-event-periods). |
| `timeZone` | string | When `period` is not `ALL` | — | IANA time zone used to compute the period. |
| `date` | string | No | Today in `timeZone` | Any date inside the wanted period, `yyyy-MM-dd`. Ignored with `ALL`. |
| `page`, `size`, `sort` | — | No | `0`, `20`, `eventDate,asc` | See [0.5](#05-pagination). |

#### Response `200 OK`

A page of:

```json
{
  "id": 10,
  "title": "Team dinner",
  "eventDate": "2026-12-20T21:30:00Z",
  "color": "#3498DB",
  "hasActiveUsers": true
}
```

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 404 | `WORKSPACE_NOT_FOUND` | No workspace has this ID. |
| 403 | `WORKSPACE_ACCESS_DENIED` | The caller is not a user of the workspace. |
| 400 | `TIME_ZONE_MISSING` | `period` is `DAY`, `WEEK` or `MONTH` and `timeZone` is missing. |
| 400 | `INVALID_TIME_ZONE` | `timeZone` is not a valid zone ID. |
| 400 | `INVALID_EVENT_PERIOD` | `period` is not one of the four values. |
| 400 | `INVALID_REQUEST_PARAMETER` | `date` is not a `yyyy-MM-dd` date. |

#### curl example

```bash
curl -X GET "$BASE_URL/workspaces/1/events?period=MONTH&timeZone=America/Argentina/Buenos_Aires" \
  -H "Authorization: Bearer {access_token}"
```

#### Notes

- The owner also sees only the events they are assigned to.
- `timeZone` is not listed in the OpenAPI description, but the endpoint accepts it.

### 4.3 Get an event

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/events/{eventId}` |
| Method | `GET` |
| Description | Returns an event the caller is assigned to. |
| Access | Authenticated, workspace user assigned to the event |
| Headers | `Authorization: Bearer {access_token}` |

#### Response `200 OK`

```json
{
  "id": 10,
  "title": "Team dinner",
  "eventDate": "2026-12-20T21:30:00Z",
  "createdAt": "2026-12-09T19:58:06.997162Z",
  "description": "Bring dessert",
  "scope": "GLOBAL",
  "color": "#3498DB",
  "hasActiveUsers": true
}
```

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 404 | `WORKSPACE_NOT_FOUND` | No workspace has this ID. |
| 403 | `WORKSPACE_ACCESS_DENIED` | The caller is not a user of the workspace. |
| 404 | `EVENT_NOT_FOUND` | The event does not exist in this workspace. |
| 403 | `EVENT_ACCESS_DENIED` | The caller is not assigned to the event. |

#### curl example

```bash
curl -X GET $BASE_URL/workspaces/1/events/10 \
  -H "Authorization: Bearer {access_token}"
```

### 4.4 Update an event

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/events/{eventId}` |
| Method | `PATCH` |
| Description | Updates the title, date, description and/or color. |
| Access | Authenticated, workspace owner |
| Headers | `Authorization: Bearer {access_token}`, `Content-Type: application/json` |

#### Request body

| Field | Type | Required | Validation | Example |
|---|---|---|---|---|
| `title` | string | No | 3 to 150 characters | `"Team lunch"` |
| `eventDate` | string | No | Same rules as in [4.1](#41-create-an-event) | `"2026-12-21T13:00-03:00"` |
| `description` | string | No | At most 500 characters | `"Bring dessert"` |
| `color` | string | No | 4 to 7 characters; `#RGB` or `#RRGGBB` | `"#E74C3C"` |

#### Response `200 OK`

Same body as [4.3](#43-get-an-event), with the new values.

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 400 | `VALIDATION_ERROR` | A field breaks a rule of the Validation column. |
| 400 | `INVALID_EVENT_DATE_FORMAT` | `eventDate` does not match the format. |
| 400 | `INVALID_EVENT_DATE_VALUE` | `eventDate` is not a real date. |
| 404 | `WORKSPACE_NOT_FOUND` | No workspace has this ID. |
| 403 | `WORKSPACE_ACCESS_DENIED` | The caller is not a user of the workspace. |
| 403 | `WORKSPACE_ROLE_DENIED` | The caller is not the owner. |
| 404 | `EVENT_NOT_FOUND` | The event does not exist in this workspace. |
| 400 | `EVENT_DATE_LIMIT_EXCEEDED` | `eventDate` is more than 12 months ahead. |
| 400 | `INVALID_COLOR_FORMAT` | `color` is not `#RGB` or `#RRGGBB`. |

#### curl example

```bash
curl -X PATCH $BASE_URL/workspaces/1/events/10 \
  -H "Authorization: Bearer {access_token}" \
  -H "Content-Type: application/json" \
  -d '{"title": "Team lunch"}'
```

#### Notes

- `scope` cannot be changed.
- The owner does not need to be assigned to the event to update it.

### 4.5 Delete an event

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/events/{eventId}` |
| Method | `DELETE` |
| Description | Deletes an event and its assignments. |
| Access | Authenticated, workspace owner |
| Headers | `Authorization: Bearer {access_token}` |

#### Response `204 No Content`

No response body.

#### Errors

The common access errors of [0.7](#07-access-levels), plus `404 EVENT_NOT_FOUND`.

#### curl example

```bash
curl -X DELETE $BASE_URL/workspaces/1/events/10 \
  -H "Authorization: Bearer {access_token}"
```

### 4.6 Assign users to an event

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/events/{eventId}/users` |
| Method | `POST` |
| Description | Assigns workspace users to a `SPECIFIC` event. |
| Access | Authenticated, workspace owner |
| Headers | `Authorization: Bearer {access_token}`, `Content-Type: application/json` |

#### Request body

| Field | Type | Required | Validation | Example |
|---|---|---|---|---|
| `userIds` | array of integers | Yes | Not empty; no duplicates; every ID is an existing user | `[2, 3]` |

#### Response `201 Created`

```json
{
  "eventId": 11,
  "userIds": [2, 3]
}
```

`userIds` lists only the users newly assigned by this call.

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 400 | `VALIDATION_ERROR` | `userIds` is missing or empty, has duplicates, or contains an ID with no user. |
| 404 | `WORKSPACE_NOT_FOUND` | No workspace has this ID. |
| 403 | `WORKSPACE_ACCESS_DENIED` | The caller is not a user of the workspace. |
| 403 | `WORKSPACE_ROLE_DENIED` | The caller is not the owner. |
| 404 | `EVENT_NOT_FOUND` | The event does not exist in this workspace. |
| 409 | `EVENT_NOT_ASSIGNABLE` | The event is `GLOBAL`. |
| 403 | `WORKSPACE_ACCESS_DENIED` | A target user is not a user of the workspace. The message names that `userId`. |

#### curl example

```bash
curl -X POST $BASE_URL/workspaces/1/events/11/users \
  -H "Authorization: Bearer {access_token}" \
  -H "Content-Type: application/json" \
  -d '{"userIds": [2, 3]}'
```

#### Notes

- Users already assigned are skipped without error.
- If one target user is not in the workspace, nobody is assigned.

### 4.7 List event users

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/events/{eventId}/users` |
| Method | `GET` |
| Description | Lists the users assigned to an event. |
| Access | Authenticated, workspace user assigned to the event |
| Headers | `Authorization: Bearer {access_token}` |

#### Query params

| Name | Type | Required | Default | Description |
|---|---|---|---|---|
| `page`, `size`, `sort` | — | No | `0`, `20`, `user.firstName,asc` | See [0.5](#05-pagination). |

#### Response `200 OK`

A page of:

```json
{
  "userId": 2,
  "firstName": "Jane",
  "lastName": "Doe"
}
```

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 404 | `WORKSPACE_NOT_FOUND` | No workspace has this ID. |
| 403 | `WORKSPACE_ACCESS_DENIED` | The caller is not a user of the workspace. |
| 404 | `EVENT_NOT_FOUND` | The event does not exist in this workspace. |
| 403 | `EVENT_ACCESS_DENIED` | The caller is not assigned to the event. |

#### curl example

```bash
curl -X GET $BASE_URL/workspaces/1/events/11/users \
  -H "Authorization: Bearer {access_token}"
```

### 4.8 Remove a user from an event

| Attribute | Detail |
|---|---|
| URL | `/workspaces/{workspaceId}/events/{eventId}/users/{userId}` |
| Method | `DELETE` |
| Description | Removes a user from a `SPECIFIC` event. |
| Access | Authenticated, workspace owner |
| Headers | `Authorization: Bearer {access_token}` |

#### Response `204 No Content`

No response body.

#### Errors

| Status | Code | When it occurs |
|---|---|---|
| 404 | `WORKSPACE_NOT_FOUND` | No workspace has this ID. |
| 403 | `WORKSPACE_ACCESS_DENIED` | The caller is not a user of the workspace. |
| 403 | `WORKSPACE_ROLE_DENIED` | The caller is not the owner. |
| 404 | `EVENT_NOT_FOUND` | The event does not exist in this workspace. |
| 409 | `EVENT_NOT_ASSIGNABLE` | The event is `GLOBAL`. |
| 404 | `USER_NOT_ASSIGNED_TO_EVENT` | The target user is not assigned to the event. |

#### curl example

```bash
curl -X DELETE $BASE_URL/workspaces/1/events/11/users/2 \
  -H "Authorization: Bearer {access_token}"
```

#### Notes

- The owner can remove themselves from a `SPECIFIC` event. They can still update and delete it, but no longer read it with [4.3](#43-get-an-event).

---

## Appendix A. Data models and enums

### Enums

| Enum | Values | Used in |
|---|---|---|
| `WorkspaceRole` | `OWNER`, `MEMBER` | `userRole`, `role` in workspace responses; `role` filter of [3.2](#32-list-my-workspaces) |
| `EventScope` | `GLOBAL`, `SPECIFIC` | `scope` of events |
| `EventPeriod` | `DAY`, `WEEK`, `MONTH`, `ALL` | `period` query parameter |
| `UserRole` | `USER` | Access token `role` claim (not exposed in responses) |

### Resources

| Resource | Fields exposed by the API |
|---|---|
| User | `id`, `email`, `firstName`, `lastName`, `createdAt` |
| Workspace | `id`, `name`, `color`, `archived`, `createdAt`, plus the caller's `userRole` |
| Workspace user | `id` (user ID), `firstName`, `lastName`, `role` |
| Invite code | `inviteCode`, `inviteEnabled`, `createdAt`, `lastRegeneratedAt` |
| Event | `id`, `title`, `eventDate`, `description`, `scope`, `color`, `hasActiveUsers`, `createdAt` |
| Event user | `userId`, `firstName`, `lastName` |

`hasActiveUsers` is `true` when more than one user is assigned to the event.

## Appendix B. Business rules

### B.1 Workspace lifecycle

1. **Create:** the creator becomes `OWNER` and an enabled invite code is generated.
2. **Join:** other users join as `MEMBER` with the invite code, up to 50 users in total.
3. **Archive / unarchive:** the owner toggles the `archived` flag at any time.
4. **Delete:** only an archived workspace can be deleted. Its events, event assignments, memberships and invite code are deleted with it.

The owner cannot leave the workspace or be removed from it, and cannot delete the account while owning any workspace.

### B.2 Invite codes

- 12 characters from `A-Z` and `0-9`, generated with `SecureRandom`.
- Stored twice: as a SHA-256 hash (to find the workspace when someone joins) and encrypted with AES/GCM (so the owner can read it again).
- Joining uppercases and trims the code, then looks up its hash.
- Disabling keeps the code; enabling makes it work again. Regenerating replaces it, so the old code no longer matches.

### B.3 Event assignments

- **`GLOBAL` events:** assigned to every workspace user when created, and to every user who joins later. Users cannot be assigned to or removed from them by hand (`EVENT_NOT_ASSIGNABLE`).
- **`SPECIFIC` events:** assigned to the creating owner; the owner adds and removes users with [4.6](#46-assign-users-to-an-event) and [4.8](#48-remove-a-user-from-an-event). Only workspace users can be assigned.
- **Leaving or removal:** a user who leaves or is removed from a workspace loses all their assignments in that workspace.
- **Account deletion:** removes all the user's assignments.
- **Visibility:** users, including the owner, see and read only the events they are assigned to.
- `hasActiveUsers` is recalculated after each change of assignments.

### B.4 Event periods

`DAY`, `WEEK` and `MONTH` are computed in the `timeZone` given, around `date` (or today in that zone):

| Period | Start (inclusive) | End (exclusive) |
|---|---|---|
| `DAY` | 00:00 of the day | 00:00 of the next day |
| `WEEK` | 00:00 of Monday of that week | 00:00 of the next Monday |
| `MONTH` | 00:00 of the 1st of that month | 00:00 of the 1st of the next month |
| `ALL` | No date filter | — |

### B.5 Event dates

- Sent with an offset (`yyyy-MM-dd'T'HH:mm±HH:mm`), stored and returned in UTC.
- Must be in the present or future, and not later than 12 months from now.

### B.6 Sessions

- Login creates a refresh token; refresh revokes it and creates a new one.
- Logout revokes one refresh token. A password change revokes all of them.
- Access tokens are not revoked; they expire on their own.

## Appendix C. Global error table

| Status | Code | Message |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Validation failed for the request |
| 400 | `INVALID_REQUEST_BODY` | Malformed JSON in request body |
| 400 | `MISSING_REQUEST_PARAMETER` | Missing required request parameter |
| 400 | `INVALID_REQUEST_PARAMETER` | Invalid request parameter value |
| 400 | `INVALID_PASSWORD_FORMAT` | The password must be at least 8 characters long, include at least one uppercase letter, one lowercase letter, one number, and must not contain whitespace characters |
| 400 | `INVALID_COLOR_FORMAT` | Invalid color format. Use a valid hexadecimal color code (#RRGGBB or #RGB) |
| 400 | `INVALID_WORKSPACE_INVITE_CODE` | The workspace invite code is invalid |
| 400 | `INVALID_EVENT_DATE_FORMAT` | The event date format is invalid. Use yyyy-MM-dd'T'HH:mm±HH:mm |
| 400 | `INVALID_EVENT_DATE_VALUE` | The event date value is invalid. Please provide a real calendar date |
| 400 | `INVALID_EVENT_SCOPE` | The event scope is invalid. Valid values are GLOBAL or SPECIFIC |
| 400 | `INVALID_EVENT_PERIOD` | Event period must be DAY, WEEK, MONTH or ALL |
| 400 | `TIME_ZONE_MISSING` | Time zone is required for DAY, WEEK, or MONTH periods |
| 400 | `INVALID_TIME_ZONE` | Invalid time zone. Use a valid IANA time zone |
| 400 | `EVENT_DATE_LIMIT_EXCEEDED` | Event date exceeds the maximum allowed range |
| 401 | `ACCESS_TOKEN_INVALID` | The access token is invalid |
| 401 | `ACCESS_TOKEN_EXPIRED` | The access token has expired |
| 401 | `BAD_CREDENTIALS` | Invalid email or password |
| 401 | `EMAIL_NOT_FOUND` | Email address not found |
| 401 | `REFRESH_TOKEN_NOT_FOUND` | Refresh token not found |
| 401 | `REFRESH_TOKEN_EXPIRED` | The refresh token has expired |
| 403 | `REFRESH_TOKEN_REVOKED` | Refresh token has been revoked |
| 403 | `ACCESS_DENIED` | Access denied |
| 403 | `INVALID_PASSWORD` | The current password provided is incorrect |
| 403 | `WORKSPACE_ACCESS_DENIED` | You do not have access to this workspace |
| 403 | `WORKSPACE_ROLE_DENIED` | Insufficient permissions for this workspace |
| 403 | `WORKSPACE_OPERATION_NOT_ALLOWED` | This workspace operation is not allowed |
| 403 | `EVENT_ACCESS_DENIED` | You do not have access to this event |
| 404 | `USER_NOT_FOUND` | User not found |
| 404 | `WORKSPACE_NOT_FOUND` | Workspace not found |
| 404 | `WORKSPACE_USER_NOT_FOUND` | User not found in this workspace |
| 404 | `WORKSPACE_INVITE_CODE_NOT_FOUND` | Workspace invite code not found |
| 404 | `EVENT_NOT_FOUND` | Event not found |
| 404 | `USER_NOT_ASSIGNED_TO_EVENT` | User is not assigned to this event |
| 404 | `RESOURCE_NOT_FOUND` | Requested resource not found |
| 405 | `METHOD_NOT_ALLOWED` | HTTP method not supported for this endpoint |
| 409 | `EMAIL_ALREADY_EXISTS` | This email is already registered |
| 409 | `USER_ALREADY_IN_WORKSPACE` | User already belongs to this workspace |
| 409 | `WORKSPACE_INVITE_CODE_DISABLED` | This workspace invite code is disabled |
| 409 | `WORKSPACE_CAPACITY_EXCEEDED` | This workspace has reached its maximum user capacity |
| 409 | `WORKSPACE_EVENT_LIMIT_EXCEEDED` | This workspace has reached its maximum event limit |
| 409 | `WORKSPACE_NOT_ARCHIVED` | Workspace must be archived before deletion |
| 409 | `WORKSPACE_OWNER_RESTRICTION` | Account deletion is restricted while owning one or more workspaces |
| 409 | `EVENT_NOT_ASSIGNABLE` | Users can only be assigned to SPECIFIC events |
| 415 | `UNSUPPORTED_MEDIA_TYPE` | Unsupported request Content-Type |
| 500 | `INTERNAL_ERROR` | Internal server error. Please try again later |

Notes:

- `WORKSPACE_ACCESS_DENIED` can carry a more specific message in [4.6](#46-assign-users-to-an-event).
- `EMAIL_NOT_FOUND` and `ACCESS_DENIED` are mapped by the code but no endpoint is expected to return them: login reports an unknown email as `BAD_CREDENTIALS`, and every user has the `USER` role that the endpoints require.
- `INTERNAL_ERROR` is returned for every exception without a specific mapping (`@ExceptionHandler(Exception.class)`), including invite code encryption and hashing failures.
- `RESOURCE_NOT_FOUND` is returned for an unknown path, `METHOD_NOT_ALLOWED` for an HTTP method the path does not support and `UNSUPPORTED_MEDIA_TYPE` for a `Content-Type` the endpoint does not accept. They are not repeated in each endpoint's error table. Authentication is checked first, so outside the public paths a request without a valid access token gets `401` instead.
- `INVALID_REQUEST_PARAMETER` is also returned for a `sort` on an unknown field (see [0.5](#05-pagination)).

## Appendix D. End-to-end flow

1. The owner registers and logs in ([1.1](#11-register), [1.2](#12-log-in)).
2. The owner creates a workspace and receives its invite code ([3.1](#31-create-a-workspace)).
3. A second user registers, logs in and joins with the code ([3.12](#312-join-a-workspace)).
4. The owner creates a `GLOBAL` event; both users are assigned ([4.1](#41-create-an-event)).
5. The owner creates a `SPECIFIC` event and assigns the second user ([4.6](#46-assign-users-to-an-event)).
6. Each user lists their events for the month in their time zone ([2.5](#25-list-my-events), [4.2](#42-list-events)).
7. When the access token expires, the client refreshes the tokens ([1.3](#13-refresh-tokens)).
8. To close the workspace, the owner archives it and then deletes it ([3.5](#35-archive-a-workspace), [3.7](#37-delete-a-workspace)).
