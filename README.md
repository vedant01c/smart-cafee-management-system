# Express.js Demo Application

A beginner-friendly Node.js + Express.js project that demonstrates core framework features including routing, middleware, the Pug view engine, and 404 error handling.

---

## 📁 Project Structure

```
cafe management/
├── app.js              ← Main server file
├── package.json        ← Project metadata & dependencies
├── README.md           ← This file
└── views/
    └── index.pug       ← Pug HTML template for the home page
```

---

## 🚀 Getting Started

### 1. Install dependencies

Open a terminal in the project folder and run:

```bash
npm install
```

This installs **Express** and **Pug** (and optionally **nodemon** for development).

### 2. Start the server

```bash
npm start
```

You should see:

```
✅  Server is running at http://localhost:3000
Available routes:
   GET  http://localhost:3000/
   GET  http://localhost:3000/hi
   GET  http://localhost:3000/welcome
   ALL  http://localhost:3000/all
   USE  http://localhost:3000/hello
```

### 3. (Optional) Auto-restart on file changes

```bash
npm run dev
```

---

## 🌐 Routes & Features

| Method | URL                              | What it demonstrates                       |
|--------|----------------------------------|--------------------------------------------|
| GET    | http://localhost:3000/           | `app.get('/')`, `res.render()`, Pug engine, `req.app` / `res.app` |
| GET    | http://localhost:3000/hi         | Simple `res.send()` response               |
| GET    | http://localhost:3000/welcome    | Simple `res.send()` response               |
| ALL    | http://localhost:3000/all        | `app.all()` — handles every HTTP method    |
| ANY    | http://localhost:3000/hello      | `app.use()` middleware-style route         |
| ANY    | http://localhost:3000/notexist   | 404 catch-all handler                      |

---

## 🧪 Testing Each Route

### `GET /` — Home page (Pug template)
Open in your browser:
```
http://localhost:3000/
```
Renders `views/index.pug` with a title, welcome message, and navigation links.  
Check your terminal — you will see `req.app === app: true` and `res.app === app: true` logged.

---

### `GET /hi` — Hi route
```
http://localhost:3000/hi
```
Browser displays: **Hi!**

---

### `GET /welcome` — Welcome route
```
http://localhost:3000/welcome
```
Browser displays: **Welcome**

---

### `ALL /all` — Handles all HTTP methods
**Browser (GET):**
```
http://localhost:3000/all
```

**Test other methods with curl:**
```bash
# POST
curl -X POST http://localhost:3000/all

# PUT
curl -X PUT http://localhost:3000/all

# DELETE
curl -X DELETE http://localhost:3000/all
```
All return a message confirming the method that was used.

---

### `app.use /hello` — Middleware route
```
http://localhost:3000/hello
```
Browser displays: **Hello world! Response from app.use().**

---

### 404 Handler
```
http://localhost:3000/anything-else
```
Browser displays a styled **404 – Page Not Found** message.

---

## ⚙️ Express Features Covered

| Feature | Where |
|---|---|
| `express()` app initialization | `app.js` line 8 |
| `app.set('view engine', 'pug')` | `app.js` line 15 |
| `app.set('views', path.join(...))` | `app.js` line 16 |
| `express.urlencoded()` middleware | `app.js` line 19 |
| `app.get('/')` with `res.render()` | `app.js` line 31 |
| `req.app` and `res.app` | `app.js` lines 34-35 |
| `app.get('/hi')` and `app.get('/welcome')` | `app.js` lines 45-51 |
| `app.all('/all')` | `app.js` line 57 |
| `app.use('/hello', ...)` | `app.js` line 66 |
| 404 catch-all `app.use()` | `app.js` line 76 |
| `app.listen()` | `app.js` line 87 |

---

## 📦 Dependencies

| Package | Purpose |
|---|---|
| `express` | Web framework |
| `pug` | HTML template engine |
| `nodemon` *(dev)* | Auto-restart server on file changes |
