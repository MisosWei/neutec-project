/** 使用者角色 */
export enum UserRole {
  /** 可編輯、刪除所有文章 */
  ADMIN = 'ADMIN',
  /** 只能編輯、刪除自己的文章 */
  USER = 'USER',
}
