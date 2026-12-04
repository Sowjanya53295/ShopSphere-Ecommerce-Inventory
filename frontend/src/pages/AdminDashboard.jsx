import { useCallback, useEffect, useState } from 'react';
import { apiRequest } from '../services/api';
import { getInventoryTransactions } from '../services/inventoryService';
import './AdminDashboard.css';

const TABS = ['Overview', 'Products', 'Orders', 'Inventory', 'Inventory History'];

const NEXT_STATUS = {
  PLACED: 'CONFIRMED',
  CONFIRMED: 'PROCESSING',
  PROCESSING: 'SHIPPED',
  SHIPPED: 'DELIVERED'
};

const emptyProduct = {
  name: '',
  description: '',
  price: '',
  quantity: ''
};

const money = value =>
  `₹${Number(value || 0).toLocaleString('en-IN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  })}`;

function AdminDashboard() {
  const [activeTab, setActiveTab] = useState('Overview');
  const [products, setProducts] = useState([]);
  const [orders, setOrders] = useState([]);
  const [inventory, setInventory] = useState([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const [productForm, setProductForm] = useState(emptyProduct);
  const [editingProductId, setEditingProductId] = useState(null);
  const [stockProductId, setStockProductId] = useState('');
  const [stockQuantity, setStockQuantity] = useState('');
  const [reduceStockProductId, setReduceStockProductId] = useState('');
  const [reduceStockQuantity, setReduceStockQuantity] = useState('');
  const [initialQuantities, setInitialQuantities] = useState({});

  const [historyProductId, setHistoryProductId] = useState('');
  const [transactions, setTransactions] = useState([]);
  const [historyLoading, setHistoryLoading] = useState(false);
  const [historyError, setHistoryError] = useState('');
  const [historyLoaded, setHistoryLoaded] = useState(false);

  const loadDashboard = useCallback(async () => {
    setLoading(true);
    setError('');

    try {
      const [productData, orderData, inventoryData] = await Promise.all([
        apiRequest('/api/products'),
        apiRequest('/api/orders'),
        apiRequest('/api/inventory')
      ]);

      setProducts(Array.isArray(productData) ? productData : []);
      setOrders(Array.isArray(orderData) ? orderData : []);
      setInventory(Array.isArray(inventoryData) ? inventoryData : []);
    } catch (err) {
      setError(err.message || 'Unable to load admin dashboard data.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  const showNotice = message => {
    setNotice(message);
    setError('');
  };

  const resetProductForm = () => {
    setProductForm(emptyProduct);
    setEditingProductId(null);
  };

  const handleProductSubmit = async event => {
    event.preventDefault();
    setSaving(true);
    setError('');
    setNotice('');

    const quantity = Number(productForm.quantity);
    const price = Number(productForm.price);

    if (
      !productForm.name.trim() ||
      !Number.isFinite(price) ||
      price <= 0 ||
      (
        !editingProductId &&
        (!Number.isInteger(quantity) || quantity <= 0)
      )
    ) {
      setError(
        editingProductId
          ? 'Enter a product name and a positive price.'
          : 'Enter a product name, a positive price and a positive whole-number stock quantity.'
      );
      setSaving(false);
      return;
    }

    const existingProduct = editingProductId
      ? products.find(product => Number(product.id) === Number(editingProductId))
      : null;

    if (editingProductId && !existingProduct) {
      setError('Product not found. Refresh the dashboard and try again.');
      setSaving(false);
      return;
    }

    const payload = {
      name: productForm.name.trim(),
      description: productForm.description.trim(),
      price,
      quantity: existingProduct ? existingProduct.quantity : quantity
    };

    try {
      if (editingProductId) {
        await apiRequest(`/api/products/${editingProductId}`, {
          method: 'PUT',
          body: payload
        });

        showNotice('Product details updated. Inventory was not changed.');
      } else {
        const createdProduct = await apiRequest('/api/products', {
          method: 'POST',
          body: payload
        });

        try {
          await apiRequest(
            `/api/inventory/product/${createdProduct.id}/initialize`,
            {
              method: 'POST',
              body: { quantity }
            }
          );

          showNotice('Product created and initial inventory initialized.');
        } catch (inventoryError) {
          showNotice(
            `Product ${createdProduct.id} was created, but inventory initialization failed: ${inventoryError.message}. Use Initialize stock in the catalogue. Do not create the product again.`
          );
        }
      }

      resetProductForm();
      await loadDashboard();
    } catch (err) {
      setError(err.message || 'Unable to save product.');
    } finally {
      setSaving(false);
    }
  };

  const startEditingProduct = product => {
    setEditingProductId(product.id);
    setProductForm({
      name: product.name || '',
      description: product.description || '',
      price: String(product.price ?? ''),
      quantity: ''
    });
    setError('');
    setNotice('Editing product details. Existing inventory will remain unchanged.');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleInitializeStock = async product => {
    const quantity = Number(initialQuantities[product.id]);

    if (!Number.isInteger(quantity) || quantity <= 0) {
      setError(
        `Enter a positive whole-number initial quantity for product ${product.id}.`
      );
      setNotice('');
      return;
    }

    const confirmed = window.confirm(
      `Initialize inventory for "${product.name}" (ID ${product.id}) with ${quantity} units? This action creates the initial inventory record.`
    );

    if (!confirmed) return;

    setSaving(true);
    setError('');
    setNotice('');

    try {
      await apiRequest(
        `/api/inventory/product/${product.id}/initialize`,
        {
          method: 'POST',
          body: { quantity }
        }
      );

      setInitialQuantities(current => {
        const updated = { ...current };
        delete updated[product.id];
        return updated;
      });

      showNotice(
        `Inventory initialized for "${product.name}" with ${quantity} units.`
      );

      await loadDashboard();
    } catch (err) {
      setError(
        `Could not initialize inventory for product ${product.id}. ${err.message} If inventory already exists, refresh the dashboard before retrying.`
      );
    } finally {
      setSaving(false);
    }
  };

  const handleDeleteProduct = async product => {
    const confirmed = window.confirm(
      `Delete "${product.name}" (ID ${product.id})? This may fail if existing inventory or orders reference this product.`
    );

    if (!confirmed) return;

    setSaving(true);
    setError('');
    setNotice('');

    try {
      await apiRequest(`/api/products/${product.id}`, {
        method: 'DELETE'
      });
      showNotice(`Product "${product.name}" deleted.`);
      await loadDashboard();
    } catch (err) {
      setError(
        `Product could not be deleted. It may be referenced by inventory or existing orders. ${err.message}`
      );
    } finally {
      setSaving(false);
    }
  };

  const handleAddStock = async event => {
    event.preventDefault();

    const quantity = Number(stockQuantity);
    const productId = Number(stockProductId);

    if (
      !Number.isInteger(productId) ||
      productId <= 0 ||
      !Number.isInteger(quantity) ||
      quantity <= 0
    ) {
      setError('Select a product and enter a positive whole-number quantity.');
      return;
    }

    if (!inventoryByProduct.has(productId)) {
      setError('This product has no inventory record. Initialize its stock first.');
      return;
    }

    setSaving(true);
    setError('');
    setNotice('');

    try {
      await apiRequest(`/api/inventory/stock/add/${productId}`, {
        method: 'PUT',
        body: { quantity }
      });

      setStockQuantity('');
      setStockProductId('');
      showNotice(`Added ${quantity} units to product ${productId}.`);
      await loadDashboard();
    } catch (err) {
      setError(err.message || 'Unable to add stock.');
    } finally {
      setSaving(false);
    }
  };

  const handleReduceStock = async event => {
    event.preventDefault();

    const productId = Number(reduceStockProductId);
    const quantity = Number(reduceStockQuantity);
    const selectedInventory = inventoryByProduct.get(productId);

    if (
      !Number.isInteger(productId) ||
      productId <= 0 ||
      !Number.isInteger(quantity) ||
      quantity <= 0
    ) {
      setError('Select a product and enter a positive whole-number quantity.');
      return;
    }

    if (!selectedInventory) {
      setError('Inventory record not found. Initialize stock first.');
      return;
    }

    if (quantity > selectedInventory.availableQuantity) {
      setError(
        `Cannot remove ${quantity} units. Only ${selectedInventory.availableQuantity} units are available.`
      );
      return;
    }

    const product = products.find(
      item => Number(item.id) === productId
    );

    const confirmed = window.confirm(
      `Remove ${quantity} units from ${product?.name || `product ${productId}`}? This permanently reduces total stock. Reserved stock will not be affected.`
    );

    if (!confirmed) return;

    setSaving(true);
    setError('');
    setNotice('');

    try {
      await apiRequest(`/api/inventory/stock/reduce/${productId}`, {
        method: 'PUT',
        body: { quantity }
      });

      setReduceStockProductId('');
      setReduceStockQuantity('');

      showNotice(`Removed ${quantity} units from product ${productId}.`);
      await loadDashboard();
    } catch (err) {
      setError(err.message || 'Unable to reduce stock.');
    } finally {
      setSaving(false);
    }
  };

  const handleOrderStatus = async order => {
    const nextStatus = NEXT_STATUS[order.status];

    if (!nextStatus) return;

    const confirmed = window.confirm(
      `Move order #${order.id} from ${order.status} to ${nextStatus}?`
    );

    if (!confirmed) return;

    setSaving(true);
    setError('');
    setNotice('');

    try {
      await apiRequest(
        `/api/orders/${order.id}/status?status=${nextStatus}`,
        { method: 'PUT' }
      );

      showNotice(`Order #${order.id} updated to ${nextStatus}.`);
      await loadDashboard();
    } catch (err) {
      setError(err.message || 'Unable to update order status.');
    } finally {
      setSaving(false);
    }
  };

  const handleLoadHistory = async event => {
    event.preventDefault();

    if (!historyProductId) {
      setHistoryError('Select a product first.');
      return;
    }

    setHistoryLoading(true);
    setHistoryError('');
    setHistoryLoaded(false);
    setTransactions([]);

    try {
      const data = await getInventoryTransactions(historyProductId);
      setTransactions(Array.isArray(data) ? data : []);
      setHistoryLoaded(true);
    } catch (err) {
      setHistoryError(err.message || 'Unable to load inventory history.');
    } finally {
      setHistoryLoading(false);
    }
  };

  const inventoryByProduct = new Map(
    inventory.map(item => [Number(item.productId), item])
  );

  const totalAvailable = inventory.reduce(
    (sum, item) => sum + Number(item.availableQuantity || 0),
    0
  );

  const totalReserved = inventory.reduce(
    (sum, item) => sum + Number(item.reservedQuantity || 0),
    0
  );

  const pendingOrders = orders.filter(
    order => ['PLACED', 'CONFIRMED', 'PROCESSING'].includes(order.status)
  ).length;

  const totalRevenue = orders
    .filter(order => order.status !== 'CANCELLED')
    .reduce((sum, order) => sum + Number(order.totalAmount || 0), 0);

  if (loading) {
    return <div className="admin-loading">Loading admin dashboard...</div>;
  }

  return (
    <div className="admin-page">
      <header className="admin-header">
        <div>
          <p className="admin-eyebrow">SHOPSPHERE MANAGEMENT</p>
          <h1>Admin Dashboard</h1>
          <p>Manage products, customer orders and inventory.</p>
        </div>

        <button
          type="button"
          className="admin-refresh-btn"
          onClick={loadDashboard}
          disabled={saving}
        >
          Refresh data
        </button>
      </header>

      {error && <div className="admin-alert admin-alert-error">{error}</div>}
      {notice && <div className="admin-alert admin-alert-success">{notice}</div>}

      <nav className="admin-tabs" aria-label="Admin sections">
        {TABS.map(tab => (
          <button
            type="button"
            key={tab}
            className={activeTab === tab ? 'admin-tab active' : 'admin-tab'}
            onClick={() => {
              setActiveTab(tab);
              setError('');
              setNotice('');
            }}
          >
            {tab}
          </button>
        ))}
      </nav>

      {activeTab === 'Overview' && (
        <section className="admin-section">
          <h2>Store overview</h2>

          <div className="admin-stats-grid">
            <article className="admin-stat-card">
              <span>Total products</span>
              <strong>{products.length}</strong>
            </article>
            <article className="admin-stat-card">
              <span>Total orders</span>
              <strong>{orders.length}</strong>
            </article>
            <article className="admin-stat-card">
              <span>Pending orders</span>
              <strong>{pendingOrders}</strong>
            </article>
            <article className="admin-stat-card">
              <span>Inventory records</span>
              <strong>{inventory.length}</strong>
            </article>
            <article className="admin-stat-card">
              <span>Available units</span>
              <strong>{totalAvailable}</strong>
            </article>
            <article className="admin-stat-card">
              <span>Reserved units</span>
              <strong>{totalReserved}</strong>
            </article>
            <article className="admin-stat-card admin-stat-wide">
              <span>Order value excluding cancelled orders</span>
              <strong>{money(totalRevenue)}</strong>
              <small>This is order value, not verified collected revenue.</small>
            </article>
          </div>

          <div className="admin-panel">
            <h3>Recent orders</h3>
            {orders.length === 0 ? (
              <p className="admin-muted">No orders found.</p>
            ) : (
              <div className="admin-table-wrap">
                <table className="admin-table">
                  <thead>
                    <tr>
                      <th>Order ID</th>
                      <th>Customer</th>
                      <th>Amount</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {[...orders]
                      .sort((a, b) => Number(b.id) - Number(a.id))
                      .slice(0, 5)
                      .map(order => (
                        <tr key={order.id}>
                          <td>#{order.id}</td>
                          <td>{order.customerName || order.userEmail || '—'}</td>
                          <td>{money(order.totalAmount)}</td>
                          <td>
                            <span className="admin-status">{order.status}</span>
                          </td>
                        </tr>
                      ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </section>
      )}

      {activeTab === 'Products' && (
        <section className="admin-section">
          <h2>Products management</h2>

          <form className="admin-panel admin-form" onSubmit={handleProductSubmit}>
            <h3>{editingProductId ? `Edit product #${editingProductId}` : 'Add new product'}</h3>

            <label>
              Product name
              <input
                value={productForm.name}
                onChange={event =>
                  setProductForm({ ...productForm, name: event.target.value })
                }
                maxLength={150}
                required
              />
            </label>

            <label>
              Description
              <textarea
                value={productForm.description}
                onChange={event =>
                  setProductForm({ ...productForm, description: event.target.value })
                }
                maxLength={255}
                rows={3}
              />
            </label>

            <div className="admin-form-row">
              <label>
                Price (₹)
                <input
                  type="number"
                  min="0.01"
                  step="0.01"
                  value={productForm.price}
                  onChange={event =>
                    setProductForm({ ...productForm, price: event.target.value })
                  }
                  required
                />
              </label>

              {!editingProductId && (
                <label>
                  Initial stock
                  <input
                    type="number"
                    min="1"
                    step="1"
                    value={productForm.quantity}
                    onChange={event =>
                      setProductForm({ ...productForm, quantity: event.target.value })
                    }
                    required
                  />
                </label>
              )}
            </div>

            {editingProductId && (
              <p className="admin-muted">
                Product edits do not change stock. Use Inventory to add stock.
              </p>
            )}

            <div className="admin-form-actions">
              <button className="admin-primary-btn" type="submit" disabled={saving}>
                {saving ? 'Saving...' : editingProductId ? 'Save changes' : 'Create product'}
              </button>
              {editingProductId && (
                <button
                  className="admin-secondary-btn"
                  type="button"
                  onClick={resetProductForm}
                  disabled={saving}
                >
                  Cancel edit
                </button>
              )}
            </div>
          </form>

          <div className="admin-panel">
            <h3>Product catalogue ({products.length})</h3>
            <div className="admin-table-wrap">
              <table className="admin-table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Product</th>
                    <th>Price</th>
                    <th>Available stock</th>
                    <th>Reserved</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {products.map(product => {
                    const stock = inventoryByProduct.get(Number(product.id));
                    return (
                      <tr key={product.id}>
                        <td>{product.id}</td>
                        <td>
                          <strong>{product.name}</strong>
                          <small>{product.description}</small>
                        </td>
                        <td>{money(product.price)}</td>
                        <td>{stock ? stock.availableQuantity : 'Not initialized'}</td>
                        <td>{stock ? stock.reservedQuantity : '—'}</td>
                        <td>
                          <div className="admin-action-group">
                            <button
                              type="button"
                              className="admin-small-btn"
                              onClick={() => startEditingProduct(product)}
                              disabled={saving}
                            >
                              Edit
                            </button>

                            {!stock && (
                              <div className="admin-initialize-stock">
                                <input
                                  type="number"
                                  min="1"
                                  step="1"
                                  aria-label={`Initial stock quantity for ${product.name}`}
                                  placeholder="Initial quantity"
                                  value={initialQuantities[product.id] ?? ''}
                                  onChange={event =>
                                    setInitialQuantities(current => ({
                                      ...current,
                                      [product.id]: event.target.value
                                    }))
                                  }
                                  disabled={saving}
                                />
                                <button
                                  type="button"
                                  className="admin-small-btn"
                                  onClick={() => handleInitializeStock(product)}
                                  disabled={saving}
                                >
                                  Initialize stock
                                </button>
                              </div>
                            )}

                            <button
                              type="button"
                              className="admin-small-btn admin-danger-btn"
                              onClick={() => handleDeleteProduct(product)}
                              disabled={saving}
                            >
                              Delete
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                  {products.length === 0 && (
                    <tr><td colSpan="6">No products found.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </section>
      )}

      {activeTab === 'Orders' && (
        <section className="admin-section">
          <h2>Orders management</h2>
          <div className="admin-panel">
            <h3>All customer orders ({orders.length})</h3>
            <div className="admin-table-wrap">
              <table className="admin-table">
                <thead>
                  <tr>
                    <th>Order</th>
                    <th>Customer</th>
                    <th>Date</th>
                    <th>Amount</th>
                    <th>Payment</th>
                    <th>Status</th>
                    <th>Next action</th>
                  </tr>
                </thead>
                <tbody>
                  {[...orders]
                    .sort((a, b) => Number(b.id) - Number(a.id))
                    .map(order => {
                      const nextStatus = NEXT_STATUS[order.status];
                      return (
                        <tr key={order.id}>
                          <td>#{order.id}</td>
                          <td>
                            <strong>{order.customerName || '—'}</strong>
                            <small>{order.userEmail || '—'}</small>
                          </td>
                          <td>{order.createdAt ? new Date(order.createdAt).toLocaleString() : '—'}</td>
                          <td>{money(order.totalAmount)}</td>
                          <td>{order.paymentMethod || '—'}</td>
                          <td><span className="admin-status">{order.status}</span></td>
                          <td>
                            {nextStatus ? (
                              <button
                                type="button"
                                className="admin-small-btn"
                                onClick={() => handleOrderStatus(order)}
                                disabled={saving}
                              >
                                Mark {nextStatus}
                              </button>
                            ) : (
                              <span className="admin-muted">No action</span>
                            )}
                          </td>
                        </tr>
                      );
                    })}
                  {orders.length === 0 && (
                    <tr><td colSpan="7">No orders found.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </section>
      )}

      {activeTab === 'Inventory' && (
        <section className="admin-section">
          <h2>Inventory management</h2>

          <form className="admin-panel admin-form" onSubmit={handleAddStock}>
            <h3>Add received stock</h3>
            <div className="admin-form-row">
              <label>
                Product
                <select
                  value={stockProductId}
                  onChange={event => setStockProductId(event.target.value)}
                  required
                >
                  <option value="">Select product</option>
                  {products.map(product => (
                    <option
                      key={product.id}
                      value={product.id}
                      disabled={!inventoryByProduct.has(Number(product.id))}
                    >
                      {product.name} (ID: {product.id})
                      {!inventoryByProduct.has(Number(product.id))
                        ? ' — Not initialized'
                        : ''}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Quantity to add
                <input
                  type="number"
                  min="1"
                  step="1"
                  value={stockQuantity}
                  onChange={event => setStockQuantity(event.target.value)}
                  required
                />
              </label>
            </div>
            <button className="admin-primary-btn" type="submit" disabled={saving}>
              {saving ? 'Updating...' : 'Add stock'}
            </button>
          </form>

          <form className="admin-panel admin-form" onSubmit={handleReduceStock}>
            <h3>Remove damaged or unavailable stock</h3>
            <p>
              This permanently reduces total stock. Reserved units cannot be removed.
            </p>

            <div className="admin-form-row">
              <label>
                Product
                <select
                  value={reduceStockProductId}
                  onChange={event => {
                    setReduceStockProductId(event.target.value);
                    setReduceStockQuantity('');
                  }}
                  required
                >
                  <option value="">Select product</option>
                  {products.map(product => (
                    <option
                      key={product.id}
                      value={product.id}
                      disabled={!inventoryByProduct.has(Number(product.id))}
                    >
                      {product.name} (ID: {product.id})
                      {!inventoryByProduct.has(Number(product.id))
                        ? ' — Not initialized'
                        : ''}
                    </option>
                  ))}
                </select>
              </label>

              <label>
                Quantity to remove
                <input
                  type="number"
                  min="1"
                  step="1"
                  max={
                    inventoryByProduct.get(Number(reduceStockProductId))
                      ?.availableQuantity || 0
                  }
                  value={reduceStockQuantity}
                  onChange={event => setReduceStockQuantity(event.target.value)}
                  required
                />
              </label>
            </div>

            {reduceStockProductId && (
              <p>
                Available stock:{' '}
                {inventoryByProduct.get(Number(reduceStockProductId))
                  ?.availableQuantity ?? 0}
              </p>
            )}

            <button
              className="admin-primary-btn"
              type="submit"
              disabled={saving || !reduceStockProductId}
            >
              {saving ? 'Updating...' : 'Reduce stock'}
            </button>
          </form>

          <div className="admin-panel">
            <h3>Current stock levels ({inventory.length})</h3>
            <div className="admin-table-wrap">
              <table className="admin-table">
                <thead>
                  <tr>
                    <th>Product ID</th>
                    <th>Product</th>
                    <th>Total quantity</th>
                    <th>Available</th>
                    <th>Reserved</th>
                  </tr>
                </thead>
                <tbody>
                  {inventory.map(item => {
                    const product = products.find(
                      entry => Number(entry.id) === Number(item.productId)
                    );
                    return (
                      <tr key={item.id}>
                        <td>{item.productId}</td>
                        <td>{product?.name || 'Product not found'}</td>
                        <td>{item.quantity}</td>
                        <td>{item.availableQuantity}</td>
                        <td>{item.reservedQuantity}</td>
                      </tr>
                    );
                  })}
                  {inventory.length === 0 && (
                    <tr><td colSpan="5">No inventory records found.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </section>
      )}

      {activeTab === 'Inventory History' && (
        <section className="admin-section">
          <h2>Inventory transaction history</h2>

          <form className="admin-panel admin-form" onSubmit={handleLoadHistory}>
            <h3>View product stock history</h3>

            <label>
              Select product
              <select
                value={historyProductId}
                onChange={event => {
                  setHistoryProductId(event.target.value);
                  setTransactions([]);
                  setHistoryLoaded(false);
                  setHistoryError('');
                }}
                required
              >
                <option value="">Select product</option>
                {products.map(product => (
                  <option key={product.id} value={product.id}>
                    {product.name} (ID: {product.id})
                  </option>
                ))}
              </select>
            </label>

            <button
              className="admin-primary-btn"
              type="submit"
              disabled={historyLoading || !historyProductId}
            >
              {historyLoading ? 'Loading history...' : 'Load history'}
            </button>
          </form>

          {historyError && (
            <div className="admin-alert admin-alert-error">{historyError}</div>
          )}

          {historyLoaded && (
            <div className="admin-panel">
              <h3>
                Transactions for product #{historyProductId} ({transactions.length})
              </h3>

              {transactions.length === 0 ? (
                <p className="admin-muted">
                  No transaction history found for this product.
                </p>
              ) : (
                <div className="admin-table-wrap">
                  <table className="admin-table">
                    <thead>
                      <tr>
                        <th>Transaction ID</th>
                        <th>Type</th>
                        <th>Quantity</th>
                        <th>Previous available</th>
                        <th>New available</th>
                        <th>Date and time</th>
                      </tr>
                    </thead>
                    <tbody>
                      {[...transactions]
                        .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt))
                        .map(transaction => (
                          <tr key={transaction.id}>
                            <td>#{transaction.id}</td>
                            <td>
                              <span className="admin-status">
                                {transaction.transactionType || '—'}
                              </span>
                            </td>
                            <td>{transaction.quantity ?? '—'}</td>
                            <td>{transaction.previousAvailableQuantity ?? '—'}</td>
                            <td>{transaction.newAvailableQuantity ?? '—'}</td>
                            <td>
                              {transaction.createdAt
                                ? new Date(transaction.createdAt).toLocaleString()
                                : '—'}
                            </td>
                          </tr>
                        ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          )}
        </section>
      )}
    </div>
  );
}

export default AdminDashboard;
