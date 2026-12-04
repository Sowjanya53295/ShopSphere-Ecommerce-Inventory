import { useEffect, useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';

import ProductCard from '../components/ProductCard';
import { apiRequest } from '../services/api';
import { getAllInventory } from '../services/inventoryService';

function getProductCategory(name = '') {
  const productName = name.toLowerCase();

  if (/headphone|earphone|audio|speaker|power\s*bank|powerbank|webcam|ssd|tablet|galaxy\s*tab/.test(productName)) return 'Electronics';

  if (/iphone|mobile|smartphone|phone/.test(productName)) return 'Mobiles';

  if (/laptop|notebook/.test(productName)) return 'Laptops';

  if (/shirt|jeans|dress|fashion|jacket|shoes|clothing|kurti|saree|palazzo/.test(productName)) return 'Fashion';

  if (/mouse|keyboard|charger|watch|accessory|accessories|bag|backpack|handbag|suitcase|luggage/.test(productName)) return 'Accessories';

  if (/bedsheet|bed\s*sheet|water\s*bottle|bottle|furniture|sofa|chair|table|kitchen|home|mattress|decor|lamp|kettle|mixer|grinder|fryer/.test(productName)) return 'Home';

  return 'Electronics';
}

function getProductImage(name = '') {
  const productName = name.toLowerCase();

  if (/headphone|earphone/.test(productName))
    return 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=700';

  if (/power\s*bank|powerbank/.test(productName))
    return 'https://www.digifon.ng/cdn/shop/articles/4_4.png?v=1722348540';

  if (/bluetooth\s*speaker|speaker/.test(productName))
    return 'https://www.gca-global.com/smart_editor/upload/202604171651362029299041.jpg';

  if (/webcam/.test(productName))
    return 'https://i.ebayimg.com/images/g/pC8AAeSwm~Fqurog/s-l960.jpg';

  if (/external\s*ssd|\bssd\b/.test(productName))
    return 'https://www.clove.co.uk/cdn/shop/files/5e118a3c28dc53bf0f7c8d809f659716_4f608287-3ebc-434b-b78d-15707544e41f_2048x.jpg?v=1717672599';

  if (/desk\s*lamp|led\s*lamp/.test(productName))
    return 'https://www.luzete.es/30464-large_default/lampara-de-mesa-led-65w-3000-6500k-blanca-thelma.jpg';

  if (/electric\s*kettle|kettle/.test(productName))
    return 'https://www.vishalmegamart.com/dw/image/v2/BGHT_PRD/on/demandware.static/-/Sites-vmm-gm-master-catalog/default/dw48124c56/images/large/1265006441.jpg?sh=900&sw=900';

  if (/mixer\s*grinder|mixer|grinder/.test(productName))
    return 'https://vguard.com/cdn/shop/files/Hero01_323fdadf-a360-4e8d-9353-e5a554cf9d16.jpg?v=1723789987';

  if (/air\s*fryer/.test(productName))
    return 'https://pngpix.com/images/hd/versatile-cooking-options-air-fryer-png-06272024-1dzqwcmwhsaqnqb1.jpg';

  if (/bedsheet|bed\s*sheet/.test(productName))
    return 'https://img.drz.lazcdn.com/static/bd/p/c5805368fcc9123ca0319ea7d25474ce.jpg_960x960q80.jpg_.webp';

  if (/t-shirt|tshirt/.test(productName))
    return 'https://www.foildirect.de/media/10/0f/7d/1680630086/st2100-whi.jpg';

  if (/running\s*shoes|shoes/.test(productName))
    return 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=700';

  if (/water\s*bottle|bottle/.test(productName))
    return 'https://img.drz.lazcdn.com/static/bd/p/f62a47bcd5a2aad3714451658228efea.jpg_720x720q80.jpg';

  if (/travel\s*suitcase|suitcase|luggage/.test(productName))
    return 'https://cdn.shopify.com/s/files/1/0553/4203/9248/files/2_d207a5e2-c7d6-4e65-aa31-c25d4015b17f.jpg?v=1736601457';

  if (/handbag/.test(productName))
    return 'https://images.unsplash.com/photo-1584917865442-de89df76afd3?w=700';

  if (/laptop|notebook/.test(productName))
    return 'https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=700';

  if (/iphone\s*16/.test(productName))
    return 'https://www.proshop.de/Images/915x900/3298410_d8d92df00c5d.png';

  if (/samsung.*tab|galaxy\s*tab|tablet/.test(productName))
    return 'https://www.price.com.hk/space/product/605000/605995_54bee6_0.png';
  if (/mobile|smartphone|\bphone\b/.test(productName))
    return 'https://images.unsplash.com/photo-1592750475338-74b7b21085ab?w=700';

  if (/mouse/.test(productName))
    return 'https://images.unsplash.com/photo-1527814050087-3793815479db?w=700';

  if (/keyboard/.test(productName))
    return 'https://images.unsplash.com/photo-1587829741301-dc798b83add3?w=700';

  if (/watch/.test(productName))
    return 'https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=700';

  if (/charger/.test(productName))
    return 'https://images.unsplash.com/photo-1583863788434-e58a36330cf0?w=700';

  if (/backpack/.test(productName))
    return 'https://images.unsplash.com/photo-1553062407-98eeb64c6a62?w=700';

  if (/floral\s*kurti|women'?s\s*floral\s*kurti/.test(productName)) {
    return 'https://yanchi.in/cdn/shop/files/pure-fine-cotton-print-kurti-622441.jpg?v=1750161548';
  }

  return 'https://images.unsplash.com/photo-1498049794561-7780e7231661?w=700';
}

function formatCurrency(value) {
  return `\u20B9${Number(value || 0).toLocaleString('en-IN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })}`;
}

function Products() {
  const [products, setProducts] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [searchParams] = useSearchParams();
  const selectedCategory = searchParams.get('category') || '';

  useEffect(() => {
    let active = true;

    async function fetchProducts() {
      try {
        setLoading(true);
        setError('');

        const [productData, inventoryData] = await Promise.all([
          apiRequest('/api/products'),
          getAllInventory()
        ]);

        if (!Array.isArray(productData) || !Array.isArray(inventoryData)) {
          throw new Error('Invalid product or inventory data received from server.');
        }

        const inventoryByProductId = new Map(
          inventoryData.map((inventory) => [
            Number(inventory.productId),
            Number(inventory.availableQuantity)
          ])
        );

        const formattedProducts = productData.map((product) => ({
          ...product,
          category: getProductCategory(product.name),
          image: product.image || getProductImage(product.name),
          availableStock:
            inventoryByProductId.get(Number(product.id)) ?? 0
        }));

        if (active) {
          setProducts(formattedProducts);
        }
      } catch (err) {
        if (active) {
          setError(err.message || 'Unable to load products.');
        }
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    }

    fetchProducts();

    return () => {
      active = false;
    };
  }, []);

  const filteredProducts = useMemo(() => {
    return products.filter((product) => {
      const matchesSearch =
        `${product.name} ${product.description || ''} ${product.category}`
          .toLowerCase()
          .includes(search.trim().toLowerCase());

      const matchesCategory =
        !selectedCategory ||
        product.category.toLowerCase() === selectedCategory.toLowerCase();

      return matchesSearch && matchesCategory;
    });
  }, [products, search, selectedCategory]);

  if (loading) {
    return (
      <div className="products-page">
        <h2>Loading products...</h2>
      </div>
    );
  }

  if (error) {
    return (
      <div className="products-page">
        <h2>Unable to load products</h2>
        <p role="alert" style={{ color: 'red' }}>{error}</p>
      </div>
    );
  }

  return (
    <div className="products-page">
      <h1>
        {selectedCategory
          ? `${selectedCategory} Products`
          : 'Explore Our Products'}
      </h1>

      <p>Find the best products at great prices.</p>

      <input
        className="product-search"
        type="text"
        placeholder="Search products..."
        value={search}
        onChange={(event) => setSearch(event.target.value)}
      />

      {selectedCategory && (
        <p>
          <Link to="/products">View all products</Link>
        </p>
      )}

      <p>{filteredProducts.length} product(s) found</p>

      <div className="products-container">
        {filteredProducts.map((product) => (
          <div className="product-list-item" key={product.id}>
            <ProductCard product={product} />

            <p>Available stock: {product.availableStock}</p>

            {product.availableStock <= 0 && (
              <p role="status">Out of Stock</p>
            )}
          </div>
        ))}

        {filteredProducts.length === 0 && (
          <p>No products found in this category.</p>
        )}
      </div>
    </div>
  );
}

export default Products;
