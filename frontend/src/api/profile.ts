import http from '@/api/http'
import type { ProfilePayload, SiteProfile } from '@/types/profile'

/** 站点资料：读匿名可访问，写需要 site:profile:update */

export function getProfile() {
  return http.get<SiteProfile>('/profile')
}

export function updateProfile(payload: ProfilePayload) {
  return http.put<void>('/profile', payload)
}
