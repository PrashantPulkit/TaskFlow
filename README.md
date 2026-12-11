# TaskFlow

TaskFlow is a collaborative Kanban application built with React, Vite, Tailwind CSS, dnd-kit, Spring Boot, Spring Security, and MongoDB.

## Features

- JWT registration and login.
- Workspaces, existing-user invitations, boards, and default board lists.
- Task creation, editing, deletion, assignment, priorities, labels, tags, and due dates.
- Persistent drag-and-drop between and within lists.
- Workspace-owner and viewer access checks enforced by the backend.
- Dashboard sections for workspaces, boards, assigned tasks, and profile settings.
- Optional Gemini board summaries with calculated task statistics and bounded retries.

## Run locally on Windows

1. Copy `.env.example` to `.env` in the repository root and fill in local MongoDB, JWT, and optional Gemini settings. Keep `.env` private and never commit it.
2. Start the backend from `backend`:

   ```powershell
   cd backend
   mvn spring-boot:run
   ```

3. In another terminal, start the frontend:

   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

Spring Boot reads the repository-root `.env` when started from `backend`. Vite reads the same file but only exposes variables prefixed with `VITE_` to browser code.

Set `MONGODB_URI`, `MONGODB_DATABASE` (defaults to `taskflow` if the URI has no database path), and a long random `JWT_SECRET`. To enable Gemini summaries, set `GEMINI_API_KEY`; `GEMINI_MODEL` defaults to `gemini-2.5-flash`. Gemini calls are made only by the backend. Transient errors are retried up to three times; if unavailable, the board keeps its calculated statistics and displays an AI-unavailable message with a retry action.

## Tests

```powershell
cd backend
mvn test

cd ..\frontend
npm test
npm run build
```

## Deployment Considerations

Oracle Cloud Infrastructure was considered for its VM, networking, and cloud infrastructure capabilities. A no-credit-card hosting setup (Netlify/Vercel + Render + MongoDB Atlas) was selected to satisfy the assignment's deployment constraints and keep the app accessible without a paid cloud account. The app is not deployed on OCI.
