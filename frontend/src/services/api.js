
const API_BASE_URL = (
  import.meta.env.VITE_API_BASE_URL?.trim() ||
  'http://localhost:8080'
).replace(/\/+$/, '');

export async function apiRequest(endpoint, options = {}) {

  const token = localStorage.getItem('token');

  const headers = {
    ...options.headers
  };

  // Attach JWT token automatically
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  let requestBody = options.body;

  // Convert JavaScript objects into JSON
  if (
    requestBody &&
    typeof requestBody !== 'string' &&
    !(requestBody instanceof FormData)
  ) {
    headers['Content-Type'] = 'application/json';
    requestBody = JSON.stringify(requestBody);
  }

  let response;

  try {
    response = await fetch(`${API_BASE_URL}${endpoint}`, {
      ...options,
      headers,
      body: requestBody
    });
  } catch (error) {
    throw new Error(
      'Unable to connect to ShopSphere server. Please check whether the backend services are running.'
    );
  }

  const responseText = await response.text();

  let data = null;

  if (responseText) {
    try {
      data = JSON.parse(responseText);
    } catch {
      data = responseText;
    }
  }

  // Handle unauthorized requests
  if (response.status === 401) {
    throw new Error('Session expired or invalid. Please login again.');
  }

  // Handle forbidden requests
  if (response.status === 403) {
    throw new Error('You are not authorized to perform this action.');
  }

  // Handle other errors
  if (!response.ok) {
    const message =
      typeof data === 'object' && data !== null
        ? data.message || data.error
        : data;

    throw new Error(
      message || `Request failed with status ${response.status}`
    );
  }

  return data;
}
