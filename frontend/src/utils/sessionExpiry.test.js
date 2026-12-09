import { test } from 'node:test'
import assert from 'node:assert/strict'
import { sendsToSignIn } from './sessionExpiry.js'

test('a 401 while saving attendance sends the user to the sign-in page', () => {
  assert.equal(sendsToSignIn('/api/professor/meetings/4', '/professor/meetings/4'), true)
})

test('a wrong password or the "who is signed in?" check stays on the page', () => {
  assert.equal(sendsToSignIn('/api/auth/password/sign-in', '/'), false)
  assert.equal(sendsToSignIn('/api/auth/me', '/professor'), false)
})

test('nothing happens on the sign-in page itself', () => {
  assert.equal(sendsToSignIn('/api/profile', '/'), false)
})
