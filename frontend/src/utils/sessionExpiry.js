// sessionExpiry.js — what the app does when the backend answers 401 ("Please sign in first."): the session ended
// (after 8 hours, NFR-009, or after signing out in another tab), so the user goes back to the sign-in page, which
// shows "Your session expired. Please sign in again."

export const SESSION_EXPIRED_PAGE = '/?signInError=session-expired'

/**
 * Whether a 401 for this API path should send the user to the sign-in page. Not for /api/auth/... (a wrong password
 * is a 401 too, and "who is signed in?" is asked before anyone is), and not when already on the sign-in page.
 */
export function sendsToSignIn(apiPath, currentPage) {
  return !apiPath.startsWith('/api/auth/') && currentPage !== '/'
}
