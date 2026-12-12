import { object, string, type InferType } from 'yup'

/** 登入表單驗證規則，須與 API.md「欄位驗證規則」一致 */
export const loginFormSchema = object({
  email: string()
    .trim()
    .required('請輸入 Email')
    .email('Email 格式不正確')
    .max(255, 'Email 不可超過 255 字'),
  password: string().required('請輸入密碼'),
})

export type LoginForm = InferType<typeof loginFormSchema>
