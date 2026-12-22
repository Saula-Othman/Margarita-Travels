/** Answer of GET /user/users/me. Password and role stay in Keycloak. */
export interface UserProfile {
  id: number;
  userId: string;
  email: string;
  firstName: string;
  lastName: string;
  phone: string | null;
  address: string | null;
  createdAt: string;
}

export type UserProfileRequest = Pick<UserProfile, 'firstName' | 'lastName' | 'phone' | 'address'>;
