import { useCart } from '../cart/CartProvider'
import { track } from '../lib/track'
import type { MenuItem } from '../lib/types'

export default function AddToCartButton({ item }: { item: MenuItem }) {
  const cart = useCart()

  function onClick() {
    cart.add({
      itemId: item.id,
      name: item.name,
      price: item.price,
      categorySlug: item.categorySlug,
    })
    track('add_to_cart', {
      item_id: item.id,
      category: item.categorySlug,
      price: item.price,
      quantity: 1,
    })
  }

  return (
    <button
      type="button"
      id={`add-to-cart-${item.id}`}
      data-track="add-to-cart"
      aria-label={`Add ${item.name} to cart`}
      onClick={onClick}
      className="rounded-lg btn-3d bg-orange-600 px-3 py-1.5 text-sm font-medium text-white hover:bg-orange-700"
    >
      Add to cart
    </button>
  )
}
