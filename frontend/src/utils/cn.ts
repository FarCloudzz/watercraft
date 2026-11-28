import { clsx, type ClassValue } from 'clsx'
import { twMerge } from 'tailwind-merge'

/**
 * 合并 Tailwind 类名：clsx 处理条件判断，twMerge 消除冲突
 * （例如 cn('px-2', 'px-4') => 'px-4'）
 */
export function cn(...inputs: ClassValue[]): string {
  return twMerge(clsx(inputs))
}
