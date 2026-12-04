
import { Link } from 'react-router-dom';

function Home() {
  const categories = [
    { name: 'Mobiles', icon: '\u{1F4F1}' },
    { name: 'Laptops', icon: '\u{1F4BB}' },
    { name: 'Fashion', icon: '\u{1F457}' },
    { name: 'Electronics', icon: '\u{1F3A7}' },
    { name: 'Accessories', icon: '\u{231A}' },
    { name: 'Home', icon: '\u{1F3E0}' }
  ];

  return (
    <main className="home-page">
      <section className="hero">
        <div className="hero-content">
          <p className="hero-label">WELCOME TO SHOPSPHERE</p>

          <h1>
            Discover Your
            <br />
            <span>Perfect Shopping</span>
            <br />
            Experience
          </h1>

          <p className="hero-description">
            Explore amazing products, great deals and
            everything you need in one place.
          </p>

          <Link to="/products" className="shop-btn">
            Shop Now {'\u2192'}
          </Link>
        </div>

        <div className="hero-image" aria-hidden="true">
          {'\u{1F6CD}\uFE0F'}
        </div>
      </section>

      <section className="categories-section">
        <div className="section-heading">
          <h2>Shop By Category</h2>
          <p>Explore our collections</p>
        </div>

        <div className="categories-container">
          {categories.map((category) => (
            <Link
              to={`/products?category=${encodeURIComponent(category.name)}`}
              className="category-card"
              key={category.name}
            >
              <h3>
                <span aria-hidden="true">{category.icon}</span>
                {' '}{category.name}
              </h3>
            </Link>
          ))}
        </div>
      </section>

      <section className="products-section">
        <div className="section-heading">
          <h2>Explore ShopSphere</h2>
          <p>Find products for your everyday needs</p>
        </div>

        <div className="products-action">
          <Link to="/products" className="shop-btn">
            View All Products {'\u2192'}
          </Link>
        </div>
      </section>
    </main>
  );
}

export default Home;
