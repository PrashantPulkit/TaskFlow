# TaskFlow

TaskFlow is a full-stack collaborative Kanban application for organizing projects with workspaces, boards, lists, and tasks. Users can collaborate with workspace members, assign tasks, track due dates, and ask Gemini for an AI-generated board summary.

## Architecture

![TaskFlow deployment architecture created with Eraser.io, showing the Vercel UI, Render Spring Boot layers, MongoDB Atlas, and Gemini](./screenshots/taskflow-architecture.png)

The diagram was created with Eraser.io.

The UI and API are separate deployments. Vercel serves the built React app as static assets from its CDN; there is no frontend app process to sleep. The UI can remain available while the backend is idle, subject to Vercel availability. API-backed screens and actions still need the Render service.

The backend request path is **Browser → Spring MVC controller → service → Spring Data MongoDB repository → MongoDB Atlas**. Controllers handle HTTP routes and request validation, services enforce business rules and permissions, and repositories load and persist application documents. Gemini is called server-side by the AI summary flow only.

### Render free backend behavior

The current Render free web service is a small, single-instance development/hobby tier:

- **Compute:** 0.1 CPU and 512 MB RAM.
- **Idle behavior:** spins down after 15 minutes without inbound traffic; the first request wakes it, and startup takes about one minute.
- **Included use:** 750 free instance hours per workspace per calendar month; spun-down time does not consume instance hours.
- **Storage:** its local filesystem is ephemeral and can be lost when the service restarts or spins down. MongoDB Atlas holds persistent application data.
- **Availability:** free services can restart and have usage limits; Render recommends them for testing and hobby projects, not production applications.

See Render's [free service limits](https://render.com/docs/free) and [compute plan specifications](https://render.com/docs/compute-plans) for current terms. After backend inactivity, the Vercel UI may load immediately while its first API-backed request waits for Render to wake.

## Application screenshots

| Screen | Preview |
| --- | --- |
| Dashboard | ![TaskFlow dashboard showing workspace and board counts, recent boards, and upcoming tasks](./screenshots/dashboard.png) |
| My Tasks | ![TaskFlow My Tasks view with assigned work and links back to boards](./screenshots/my-tasks.png) |
| Kanban board and AI summary | ![TaskFlow Kanban board with draggable task cards and AI-generated summary statistics](./screenshots/board-ai-summary.png) |
| Task editor | ![TaskFlow task editor with priority, dates, labels, tags, and member assignment](./screenshots/task-editor.png) |

Email addresses in the supplied dashboard and task-editor screenshots have been masked in the repository copies.

## Features

### Accounts and collaboration

- Register and sign in with email and password.
- Passwords are hashed with BCrypt; authenticated API calls use JWT bearer tokens.
- Create workspaces and invite existing registered users by email.
- Workspace roles are `OWNER`, `MEMBER`, and `VIEWER`. The backend enforces access rules; workspace invitation currently adds members as `MEMBER`.
- Assign a task to multiple workspace members.

### Workspaces, boards, and lists

- Create, view, update, and delete workspaces; manage workspace members.
- Create boards within a workspace. New boards start with **Backlog**, **To Do**, **In Progress**, **Review**, and **Done** lists.
- Rename and delete boards, and open boards associated with a workspace.
- Create, rename, delete, and reorder lists through the API.

### Tasks and Kanban

- Create, view, update, and delete tasks.
- Store descriptions, multiple assignees, priority (`LOW`, `MEDIUM`, `HIGH`, `URGENT`), labels, tags, start dates, due dates, and checklist/attachment fields in the task document.
- Drag cards between lists and reorder them within a list. The board updates optimistically and saves the destination list and position through the backend; a failed save restores the previous card arrangement.
- Empty lists are valid drop targets. Cards also support keyboard-based drag and drop.
- Click a card to open its task editor.

### Dashboard

- View workspace and board counts, assigned task count, and overdue task count.
- Browse recent boards and tasks assigned to the signed-in user.
- Navigate between Dashboard, My Tasks, Workspaces, and Settings.

### Gemini board summaries

- Generate a summary from a board's lists, tasks, priorities, and due dates.
- Calculate totals, completed, pending, overdue, and high-priority counts in Java rather than asking the model to calculate them.
- Send a compact task context to Gemini from the backend only; credentials and user authentication tokens are not sent to Gemini.
- Retry transient provider/network failures up to three times. If Gemini remains unavailable or is not configured, the response retains calculated statistics and displays an AI-unavailable message with a retry action.

## Technology stack

| Area | Technologies |
| --- | --- |
| Frontend | React 18, Vite, JavaScript, Tailwind CSS, React Router, Axios, dnd-kit, Lucide React |
| Backend | Java 21, Spring Boot 3, Spring Web, Spring Security, Spring Data MongoDB, Bean Validation, Maven |
| Database | MongoDB Atlas or local MongoDB |
| Authentication | JWT and BCrypt |
| AI | Google Gemini API, called only from the backend |
| Deployment targets | Vercel frontend, Render backend, MongoDB Atlas |

## Backend package structure

```text
backend/src/main/java/com/taskflow/
├── config/       # Security, CORS, and Mongo auditing configuration
├── controller/   # Auth, user, workspace, board, list, task, and AI routes
├── dto/          # Request and response contracts
├── entity/       # User, Workspace, Board, BoardList, and Task documents
├── exception/    # API and Gemini failure handling
├── repository/   # Spring Data MongoDB repositories
├── security/     # JWT filter and token service
├── service/      # Authentication, collaboration, Kanban, and Gemini logic
└── util/         # Current authenticated user helper
```

## MongoDB data model

TaskFlow stores each document type in its own collection and relates documents using string IDs.

| Collection | Main fields and relationships |
| --- | --- |
| `users` | `id`, name, unique email, BCrypt password hash, optional avatar, timestamps |
| `workspaces` | `id`, name, description, owner ID, member ID-to-role map, timestamps |
| `boards` | `id`, name, description, workspace ID, owner ID, member IDs, visibility, background color, timestamps |
| `lists` | `id`, name, board ID, ordering position, timestamps |
| `tasks` | `id`, title, description, board ID, list ID, ordering position, creator ID, assignee IDs, priority, status, labels, tags, dates, checklist, attachment URLs, timestamps |

Task cards refer to users by ID rather than embedding user documents. List and task positions are stored so that reordering persists between sessions.

## REST API

All routes are prefixed with `/api`. Except for registration and login, routes require a valid JWT bearer token.

| Area | Method and path | Purpose |
| --- | --- | --- |
| Auth | `POST /api/auth/register` | Register and receive an authentication response |
| Auth | `POST /api/auth/login` | Sign in |
| Auth | `GET /api/auth/me` | Get the authenticated user |
| Users | `GET /api/users/search?email={query}` | Search registered users by email or name |
| Workspaces | `GET /api/workspaces` | List the current user's workspaces |
| Workspaces | `POST /api/workspaces` | Create a workspace |
| Workspaces | `GET`, `PUT`, `DELETE /api/workspaces/{id}` | Read, update, or delete a workspace |
| Members | `POST /api/workspaces/{id}/members` | Add a registered user by email |
| Members | `DELETE /api/workspaces/{id}/members/{userId}` | Remove a workspace member |
| Boards | `GET /api/boards?workspaceId={id}` | List boards in a workspace |
| Boards | `POST /api/boards` | Create a board and its default lists |
| Boards | `GET`, `PUT`, `DELETE /api/boards/{id}` | Read, update, or delete a board |
| Boards | `POST /api/boards/{id}/members` | Add a workspace member to a board |
| Lists | `GET`, `POST /api/boards/{boardId}/lists` | List or create board lists |
| Lists | `PUT`, `DELETE /api/lists/{id}` | Rename or delete a list |
| Lists | `PATCH /api/lists/{id}/position` | Change a list's position |
| Tasks | `POST /api/tasks` | Create a task |
| Tasks | `GET`, `PUT`, `DELETE /api/tasks/{id}` | Read, update, or delete a task |
| Tasks | `PATCH /api/tasks/{id}/move` | Persist a task's list and position |
| Tasks | `GET /api/boards/{boardId}/tasks` | List a board's tasks |
| Tasks | `GET /api/tasks/assigned-to-me` | List tasks assigned to the current user |
| AI | `POST /api/boards/{boardId}/ai-summary` | Generate a board summary and calculated statistics |

CRUD endpoints return JSON; registration and login include the JWT and user response. Validation and errors use HTTP status codes and a JSON error message.

## Local setup

### Requirements

- Java 21 or newer
- Maven
- Node.js and npm
- MongoDB Atlas account or a local MongoDB instance

### Configure environment

From the repository root in PowerShell:

```powershell
Copy-Item .env.example .env
notepad .env
```

Fill in values locally. Keep `.env` private and never commit it. The example contains placeholders only.

| Variable | Used by | Description |
| --- | --- | --- |
| `MONGODB_URI` | Backend | MongoDB connection string |
| `MONGODB_DATABASE` | Backend | Database name; defaults to `taskflow` |
| `JWT_SECRET` | Backend | Long, random secret used to sign JWTs |
| `GEMINI_API_KEY` | Backend | Optional Gemini key; required for AI-generated summaries |
| `GEMINI_MODEL` | Backend | Gemini model name; defaults to `gemini-2.5-flash` |
| `FRONTEND_URL` | Backend | Exact browser origin allowed by CORS |
| `SERVER_PORT` | Backend | HTTP port; defaults to `8080` |
| `VITE_API_BASE_URL` | Frontend | Backend API base URL, including `/api` |

Spring Boot imports the repository-root `.env` whether started from the repository root or `backend`. Vite reads the root environment file; only `VITE_` variables are included in frontend code. Never put database credentials, JWT secrets, or Gemini keys in `VITE_` variables.

### Start backend

In a PowerShell terminal:

```powershell
cd E:\TaskFlow\backend
mvn spring-boot:run
```

The API listens on `http://localhost:8080` by default.

### Start frontend

In a second terminal:

```powershell
cd E:\TaskFlow\frontend
npm install
npm run dev
```

Open the Vite URL printed in the terminal, usually `http://localhost:5173`.

## Docker

Docker Desktop must be running with the Linux container engine. Build the backend image from the `backend` directory (the Dockerfile is lowercase):

```powershell
cd E:\TaskFlow\backend
docker build -f .\dockerfile -t taskflow-backend:local .
```

The image build runs the Maven test suite and packages the Spring Boot application.

Start the backend container using the private root environment file:

```powershell
docker run -d --name taskflow-backend --env-file ..\.env -p 8080:8080 taskflow-backend:local
docker logs -f taskflow-backend
```

Stop and later restart the container:

```powershell
docker stop taskflow-backend
docker start taskflow-backend
```

The container exposes the backend only. Run the Vite frontend separately or deploy it to a static frontend host.

## Tests and build

Backend unit tests:

```powershell
cd E:\TaskFlow\backend
mvn test
```

Frontend tests and production build:

```powershell
cd E:\TaskFlow\frontend
npm test
npm run build
```

The frontend test command uses Node's built-in test runner. Backend tests cover board creation/permissions, task validation/permissions, AI summary statistics, and Gemini success/retry/failure handling.

## Deployment

### Frontend on Vercel

1. Import the Git repository into Vercel.
2. Set **Root Directory** to `frontend`.
3. Use the Vite framework preset, build command `npm run build`, and output directory `dist`.
4. Add the environment variable `VITE_API_BASE_URL` with the full backend API URL, for example:

   ```text
   https://taskflow-fdkf.onrender.com/api
   ```

5. Deploy the frontend. After deployment, set the backend's `FRONTEND_URL` to the exact Vercel origin (scheme and hostname, no `/api`) and redeploy/restart the backend. This is required by the backend CORS policy.

### Backend on Render

Configure the backend service with `MONGODB_URI`, `MONGODB_DATABASE`, `JWT_SECRET`, `GEMINI_API_KEY`, `GEMINI_MODEL`, and `FRONTEND_URL`. Do not expose these values as frontend variables or commit them. The backend URL currently supplied for this project is `https://taskflow-fdkf.onrender.com`.

### MongoDB Atlas

Use an Atlas database user with only the permissions the app requires. Configure Atlas network access for the backend host's outbound IP/network according to the host's current guidance. The MongoDB URI and database name are backend-only settings.

### Deployment considerations

Oracle Cloud Infrastructure was considered for its VM, networking, and cloud infrastructure capabilities. A no-credit-card hosting setup using Vercel for the frontend, Render for the backend, and MongoDB Atlas for persistence was selected to satisfy the assignment's deployment constraints and keep the app accessible without a paid cloud account. The application is not deployed on OCI.

## Known limitations

- Invitations add existing registered users by email; there is no email delivery or pending-invitation workflow.
- Checklist and attachment URL fields exist in the task model, but the current task editor does not provide checklist or attachment editing controls.
- List ordering can be changed through the API; the board UI currently focuses drag and drop on task cards.
- API response DTOs are used for authentication and AI responses; some workspace, board, list, and task routes currently serialize entity-shaped JSON.
- Gemini summaries require a valid API key, provider access, and quota. The app reports an unavailable state after bounded retries.
- The repository documents deployment configuration but does not claim that every service has been deployed or is continuously available.

## Future improvements

- Add interactive list reordering and checklist/attachment controls.
- Add explicit role selection and management in workspace settings.
- Use response DTOs consistently across all resource endpoints.
- Add broader controller integration tests and automated browser tests.
- Add configurable timeouts, rate limiting, and operational health monitoring.
