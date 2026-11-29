'use strict';

const button = document.getElementById('check-health');
const badge = document.getElementById('status-badge');
const title = document.getElementById('connection-title');
const description = document.getElementById('connection-description');
const output = document.getElementById('api-response');
const timestamp = document.getElementById('last-checked');

async function checkHealth() {
  button.disabled = true;
  button.textContent = 'Checking…';
  badge.dataset.state = 'checking';
  badge.textContent = 'Checking connection';
  title.textContent = 'Connecting to the backend…';
  description.textContent = 'Checking Spring Boot and its MySQL connection.';
  output.textContent = 'Waiting for response…';
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 12000);
  try {
    if (window.location.protocol === 'file:') {
      throw new Error('Open this page at http://localhost:8080 after starting the backend.');
    }
    const response = await fetch('/api/health', {
      headers: { Accept: 'application/json' }, cache: 'no-store', signal: controller.signal
    });
    if (!response.headers.get('content-type')?.includes('application/json')) {
      throw new Error('The server did not return JSON. Open the page through the Spring Boot server.');
    }
    const data = await response.json();
    output.textContent = JSON.stringify(data, null, 2);
    const available = response.ok && data.status === 'UP';
    badge.dataset.state = available ? 'up' : 'down';
    badge.textContent = available ? 'All systems connected' : 'Connection needs attention';
    title.textContent = available ? 'Your foundation is connected.' : 'The backend needs attention.';
    description.textContent = available
      ? 'Spring Boot is responding and the MySQL connection check passed.'
      : 'The health check did not pass. Check the backend and local database configuration.';
  } catch (error) {
    badge.dataset.state = 'down';
    badge.textContent = 'Connection unavailable';
    title.textContent = 'Let’s get you connected.';
    description.textContent = 'Start the backend, confirm MySQL is running, then try again.';
    output.textContent = error.name === 'AbortError'
      ? 'The connection check timed out. Please try again.'
      : (error instanceof TypeError ? 'Unable to reach the backend. Confirm the server is running.' : error.message);
  } finally {
    clearTimeout(timer);
    timestamp.textContent = `Last checked at ${new Date().toLocaleTimeString()}`;
    button.disabled = false;
    button.textContent = 'Check connection ↗';
  }
}

button.addEventListener('click', checkHealth);
checkHealth();
