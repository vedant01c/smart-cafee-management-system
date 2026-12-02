/**
 * app.js
 * Main server file for the Express.js demo application.
 * Demonstrates core Express features: routing, middleware, view engine, and 404 handling.
 */

const express = require('express');
const path    = require('path');

// ─── 1. Initialize the Express application ────────────────────────────────────
const app  = express();
const PORT = 3000;

// ─── 2. Configure the View Engine (Pug) ──────────────────────────────────────
app.set('view engine', 'pug');
app.set('views', path.join(__dirname, 'views'));

// ─── 3. Built-in Middleware ───────────────────────────────────────────────────
// Parse URL-encoded form data (e.g. from HTML <form> submissions)
app.use(express.urlencoded({ extended: true }));
// Parse incoming JSON request bodies
app.use(express.json());

// ─── 4. Routes ───────────────────────────────────────────────────────────────

/**
 * GET /
 * Home page — rendered with the Pug template engine.
 * Also demonstrates req.app and res.app (both reference the Express app instance).
 */
app.get('/', (req, res) => {
  // req.app and res.app both point to the same Express application instance
  console.log('req.app === app:', req.app === app); // true
  console.log('res.app === app:', res.app === app); // true

  // Render views/index.pug and pass dynamic data to the template
  res.render('index', {
    title:   'Express.js Demo',
    message: 'Hello world!'
  });
});

/**
 * GET /hi
 * Returns a simple "Hi!" text response.
 */
app.get('/hi', (req, res) => {
  res.send('Hi!');
});

/**
 * GET /welcome
 * Returns a simple "Welcome" text response.
 */
app.get('/welcome', (req, res) => {
  res.send('Welcome');
});

/**
 * ALL /all
 * Handles every HTTP method (GET, POST, PUT, DELETE, PATCH, …) on this path.
 * Useful for catch-all endpoints or API stubs.
 */
app.all('/all', (req, res) => {
  res.send(
    `app.all() caught a ${req.method} request on /all — ` +
    'This route handles every HTTP method!'
  );
});

/**
 * app.use('/hello', …)
 * Middleware-style route mounted at /hello.
 * Responds to any HTTP method whose path starts with /hello.
 */
app.use('/hello', (req, res) => {
  res.send('Hello world! Response from app.use().');
});

// ─── 5. 404 Handler (must be LAST) ───────────────────────────────────────────
/**
 * Catch-all middleware for undefined routes.
 * Express calls this when no previous route handler matched.
 */
app.use((req, res) => {
  res.status(404).send(
    `<h1>404 – Page Not Found</h1>` +
    `<p>The route <strong>${req.originalUrl}</strong> does not exist.</p>` +
    `<a href="/">← Back to Home</a>`
  );
});

// ─── 6. Start the Server ─────────────────────────────────────────────────────
app.listen(PORT, () => {
  console.log(`✅  Server is running at http://localhost:${PORT}`);
  console.log('Available routes:');
  console.log(`   GET  http://localhost:${PORT}/`);
  console.log(`   GET  http://localhost:${PORT}/hi`);
  console.log(`   GET  http://localhost:${PORT}/welcome`);
  console.log(`   ALL  http://localhost:${PORT}/all`);
  console.log(`   USE  http://localhost:${PORT}/hello`);
});
