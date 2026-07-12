export type Role = 'CUSTOMER' | 'DELIVERY_AGENT' | 'ADMIN';

export interface User {
  id: string;
  email: string;
  phone: string;
  fullName: string;
  role: Role;
  promoOptIn: boolean;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  user: User;
}

export type ProductCategory =
  | 'MILK' | 'CURD' | 'PANEER' | 'GHEE' | 'BUTTER' | 'CHEESE' | 'BUTTERMILK' | 'SWEETS' | 'OTHER';

export interface Product {
  id: string;
  name: string;
  description?: string;
  category: ProductCategory;
  price: number;
  unitLabel: string;
  imageUrl?: string;
  stockQuantity?: number;
  subscribable: boolean;
  featured: boolean;
}

export interface CartItem {
  product: Product;
  quantity: number;
}

export type OrderStatus =
  | 'PLACED' | 'CONFIRMED' | 'PREPARING' | 'OUT_FOR_DELIVERY' | 'DELIVERED' | 'CANCELLED';

export type PaymentStatus = 'PENDING' | 'PAID' | 'FAILED' | 'REFUNDED' | 'COD_PENDING';
export type PaymentMethod = 'RAZORPAY' | 'COD';

export interface Address {
  line1?: string;
  line2?: string;
  city?: string;
  pincode?: string;
  landmark?: string;
  latitude?: number;
  longitude?: number;
}

export interface OrderItem {
  productId?: string;
  productName: string;
  unitPrice: number;
  quantity: number;
  lineTotal: number;
}

export interface StatusEvent {
  status: OrderStatus;
  at: string;
  note?: string;
}

export interface Order {
  id: string;
  orderNumber: string;
  status: OrderStatus;
  items: OrderItem[];
  deliveryAddress?: Address;
  deliverySlot?: string;
  subtotal: number;
  deliveryFee: number;
  discount: number;
  total: number;
  paymentMethod: PaymentMethod;
  paymentStatus: PaymentStatus;
  razorpayOrderId?: string;
  appliedPromoCode?: string;
  statusHistory: StatusEvent[];
  createdAt: string;
}

export interface PlaceOrderRequest {
  items: { productId: string; quantity: number }[];
  deliveryAddress: Address;
  paymentMethod: PaymentMethod;
  deliverySlot?: string;
  promoCode?: string;
}

export interface CheckoutSession {
  razorpayOrderId: string;
  razorpayKeyId: string;
  amountPaise: number;
  currency: string;
  orderNumber: string;
  customerName: string;
  customerEmail: string;
  customerPhone: string;
}

export interface FarmInfo {
  name: string;
  latitude: number;
  longitude: number;
  address: string;
}

export interface Notification {
  id: string;
  type: 'ORDER' | 'PROMO' | 'SYSTEM';
  title: string;
  body: string;
  link?: string;
  read: boolean;
  createdAt: string;
}
