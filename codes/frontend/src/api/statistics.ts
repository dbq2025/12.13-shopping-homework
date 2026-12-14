import { request } from '../utils/request'

export interface Sales { month:number; quantity:number }
export interface CategoryOrders { categoryId:string; categoryName:string; orderCount:number; ratio:number }
export const monthlySales = (year:number) =>
  request<Sales[]>('GET','/admin/statistics/monthly-sales',{year})
export const categoryOrders = (year:number) =>
  request<CategoryOrders[]>('GET','/admin/statistics/category-orders',{year})
