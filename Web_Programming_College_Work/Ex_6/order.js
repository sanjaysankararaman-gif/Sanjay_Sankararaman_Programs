// Problems 7, 8 and 10: Today's Offer, Bill, Cart, Validation, Tracking and History.
// Needs menu-data.js (menuItems) loaded first.

const MAX_ITEMS = 10;
let cart = [];     // array of { id, name, price, qty }
let orders = [];   // order history

// ---------- Problem 8: functions ----------
function calculateSubtotal(price, qty) {
  return price * qty;
}

function applyCoupon(amount, code = "NONE") {
  const cleanCode = code.trim().toUpperCase();
  if (cleanCode === "CAMPUS10") {
    return amount * 0.9;               // 10% off
  }
  if (cleanCode === "FLAT30" && amount >= 150) {
    return amount - 30;                // Rs 30 off
  }
  return amount;                       // no valid coupon
}

function addGST(amount, rate = 5) {
  return amount + (amount * rate) / 100;
}

const formatRupees = (value) => `₹${value.toFixed(2)}`;

// ---------- Problem 7: switch and if-else ----------
function getDayOffer(day) {
  switch (day) {
    case "Monday":
      return { closed: false, category: "breakfast", percent: 10 };
    case "Wednesday":
      return { closed: false, category: "snacks", percent: 15 };
    case "Friday":
      return { closed: false, category: "lunch", percent: 20 };
    case "Tuesday":
    case "Thursday":
      return { closed: false, category: null, percent: 0 };
    case "Saturday":
    case "Sunday":
      return { closed: true };
    default:
      return { closed: true };
  }
}

function getPaymentMessage(mode, amount) {
  if (mode === "UPI") {
    const cashback = amount * 0.02;
    return { text: `UPI: you get 2% cashback (${formatRupees(cashback)}).`, type: "success" };
  } else if (mode === "Card") {
    if (amount < 100) {
      return { text: "Card payment is refused below ₹100.", type: "danger" };
    }
    return { text: "Card payment accepted.", type: "success" };
  } else if (mode === "Cash") {
    return { text: "Cash: keep exact change ready.", type: "warning" };
  } else {
    return { text: "Please choose a payment mode.", type: "warning" };
  }
}

// ---------- Elements ----------
const daySelect = document.getElementById("day");
const checkOfferBtn = document.getElementById("checkOffer");
const offerResult = document.getElementById("offerResult");
const paymentFeedback = document.getElementById("paymentFeedback");

const nameInput = document.getElementById("custName");
const mobileInput = document.getElementById("mobile");
const customerType = document.getElementById("customerType");
const pickupInput = document.getElementById("pickupTime");

const itemSelect = document.getElementById("item");
const qtyInput = document.getElementById("qty");
const couponInput = document.getElementById("coupon");
const addToCartBtn = document.getElementById("addToCart");
const cartAlert = document.getElementById("cartAlert");
const cartList = document.getElementById("cartList");
const cartBadge = document.getElementById("cartBadge");
const cartFeedback = document.getElementById("cartFeedback");

const billBody = document.getElementById("billBody");
const placeOrderBtn = document.getElementById("placeOrder");
const confirmCard = document.getElementById("confirmCard");
const confirmBody = document.getElementById("confirmBody");
const trackingBox = document.getElementById("tracking");
const spinner = document.getElementById("spinner");
const progressBar = document.getElementById("progressBar");
const historyBody = document.getElementById("historyBody");

function setAlert(element, message, type) {
  element.className = `alert alert-${type} mt-3`;
  element.textContent = message;
}

// Fill the item dropdown from the menu array
menuItems.forEach(function (item) {
  itemSelect.add(new Option(`${item.name} (₹${item.price})`, item.id));
});

// ---------- Cart ----------
function totalQty() {
  return cart.reduce((sum, line) => sum + line.qty, 0);
}

function addToCart(id, qty) {
  const item = menuItems.find((m) => m.id === id);
  if (totalQty() + qty > MAX_ITEMS) {
    setAlert(cartAlert, `You can order up to ${MAX_ITEMS} items per order. Your cart has ${totalQty()}.`, "danger");
    return;
  }

  const line = cart.find((c) => c.id === id);
  if (line) {
    line.qty += qty;
  } else {
    cart.push({ id: item.id, name: item.name, price: item.price, qty: qty });
  }
  setAlert(cartAlert, `${item.name} added to your cart.`, "success");
  refresh();
}

function changeQty(id, delta) {
  const line = cart.find((c) => c.id === id);
  if (!line) return;

  if (delta > 0 && totalQty() >= MAX_ITEMS) {
    setAlert(cartAlert, `The limit is ${MAX_ITEMS} items per order.`, "danger");
    return;
  }
  line.qty += delta;
  cart = cart.filter((c) => c.qty > 0);   // remove a line when its qty reaches 0
  refresh();
}

function removeFromCart(id) {
  cart = cart.filter((c) => c.id !== id);
  refresh();
}

function renderCart() {
  cartBadge.textContent = totalQty();

  if (cart.length === 0) {
    cartList.innerHTML = `<li class="list-group-item text-muted">Your cart is empty.</li>`;
    return;
  }

  cartList.innerHTML = cart
    .map((line) => `
      <li class="list-group-item d-flex justify-content-between align-items-center">
        <span>${line.name} &times; ${line.qty} <small class="text-muted">(${formatRupees(line.price * line.qty)})</small></span>
        <span class="btn-group btn-group-sm">
          <button type="button" class="btn btn-outline-secondary" data-action="dec" data-id="${line.id}">&minus;</button>
          <button type="button" class="btn btn-outline-secondary" data-action="inc" data-id="${line.id}">+</button>
          <button type="button" class="btn btn-outline-danger" data-action="remove" data-id="${line.id}">Remove</button>
        </span>
      </li>`)
    .join("");
}

// One listener handles every +, − and Remove button
cartList.addEventListener("click", function (event) {
  const button = event.target.closest("button[data-action]");
  if (!button) return;

  const id = Number(button.dataset.id);
  if (button.dataset.action === "inc") changeQty(id, 1);
  if (button.dataset.action === "dec") changeQty(id, -1);
  if (button.dataset.action === "remove") removeFromCart(id);
});

// ---------- Bill ----------
function calculateBill() {
  const subtotal = cart.reduce((sum, line) => sum + calculateSubtotal(line.price, line.qty), 0);
  const afterCoupon = applyCoupon(subtotal, couponInput.value || "NONE");
  const discount = subtotal - afterCoupon;
  const gst = addGST(afterCoupon, 5) - afterCoupon;

  let delivery = 0;
  let deliveryText;
  if (customerType.value === "Day Scholar") {
    deliveryText = "Pickup only";
  } else {
    delivery = cart.length > 0 && afterCoupon < 200 ? 20 : 0;
    deliveryText = delivery === 0 ? "Free" : formatRupees(delivery);
  }

  const total = afterCoupon + gst + delivery;
  return { subtotal, discount, gst, delivery, deliveryText, total };
}

function renderBill(bill) {
  billBody.innerHTML = `
    <tr><th>Subtotal</th><td class="text-end">${formatRupees(bill.subtotal)}</td></tr>
    <tr><th>Coupon discount</th><td class="text-end">&minus;${formatRupees(bill.discount)}</td></tr>
    <tr><th>GST (5%)</th><td class="text-end">${formatRupees(bill.gst)}</td></tr>
    <tr><th>Delivery</th><td class="text-end">${bill.deliveryText}</td></tr>
    <tr class="table-primary fw-bold"><th>Grand total</th><td class="text-end">${formatRupees(bill.total)}</td></tr>`;
}

// ---------- Validation ----------
function markField(input, ok) {
  input.classList.toggle("is-valid", ok);
  input.classList.toggle("is-invalid", !ok);
}

function checkName() {
  const letters = nameInput.value.replace(/[^A-Za-z]/g, "");
  return letters.length >= 3;
}

function checkMobile() {
  return /^\d{10}$/.test(mobileInput.value.trim());
}

function checkPickup() {
  const time = pickupInput.value;
  return time !== "" && time >= "08:00" && time <= "18:00";
}

function checkPayment() {
  const ok = Boolean(document.querySelector('input[name="payment"]:checked'));
  paymentFeedback.classList.toggle("d-block", !ok);
  return ok;
}

function checkCart() {
  const ok = cart.length > 0;
  cartFeedback.classList.toggle("d-block", !ok);
  return ok;
}

function formIsValid() {
  const nameOk = checkName();
  const mobileOk = checkMobile();
  const pickupOk = checkPickup();
  const paymentOk = checkPayment();
  const cartOk = checkCart();
  return nameOk && mobileOk && pickupOk && paymentOk && cartOk;
}

// Re-draw everything that depends on the cart and the form
function refresh() {
  renderCart();
  renderBill(calculateBill());
  placeOrderBtn.disabled = !formIsValid();
}

// ---------- History and tracking ----------
function renderHistory() {
  if (orders.length === 0) {
    historyBody.innerHTML = `<tr><td colspan="4" class="text-muted">No orders yet.</td></tr>`;
    return;
  }
  historyBody.innerHTML = orders
    .map((o) => `<tr><td>${o.id}</td><td>${o.items}</td><td>${formatRupees(o.total)}</td><td>${o.status}</td></tr>`)
    .join("");
}

const stages = ["Received", "Preparing", "Packed", "Ready"];

function startTracking(order) {
  trackingBox.classList.remove("d-none");
  spinner.classList.remove("d-none");

  let step = 0;
  function nextStage() {
    step++;
    order.status = stages[step - 1];
    progressBar.style.width = `${step * 25}%`;
    progressBar.textContent = order.status;
    renderHistory();

    if (step < stages.length) {
      setTimeout(nextStage, 1500);
    } else {
      spinner.classList.add("d-none");
    }
  }
  nextStage();
}

// ---------- Event listeners ----------

// Problem 7: Check Offer (anonymous callback)
checkOfferBtn.addEventListener("click", function () {
  const day = daySelect.value;
  const mode = document.querySelector('input[name="payment"]:checked')?.value;
  const amount = calculateBill().total;
  const offer = getDayOffer(day);

  if (offer.closed) {
    setAlert(offerResult, `The canteen is closed on ${day}.`, "danger");
    return;
  }

  const payment = getPaymentMessage(mode, amount);
  const offerText = offer.percent > 0
    ? `${day}: ${offer.percent}% off ${offer.category}.`
    : `${day}: no offer today.`;

  setAlert(offerResult, `${offerText} ${payment.text}`, payment.type);
});

// Add to cart
addToCartBtn.addEventListener("click", function () {
  const id = Number(itemSelect.value);
  const qty = Math.max(1, Math.floor(Number(qtyInput.value)));
  addToCart(id, qty);
});

// Live validation for the details fields
nameInput.addEventListener("input", function () {
  markField(nameInput, checkName());
  refresh();
});
mobileInput.addEventListener("input", function () {
  markField(mobileInput, checkMobile());
  refresh();
});
pickupInput.addEventListener("input", function () {
  markField(pickupInput, checkPickup());
  refresh();
});
customerType.addEventListener("change", refresh);
couponInput.addEventListener("input", refresh);
document.querySelectorAll('input[name="payment"]').forEach(function (radio) {
  radio.addEventListener("change", refresh);
});

// Problem 8 and 10: Place Order (anonymous callback)
placeOrderBtn.addEventListener("click", function () {
  if (!formIsValid()) return;

  const bill = calculateBill();
  const order = {
    id: "CE" + Date.now().toString().slice(-6),
    items: cart.map((line) => `${line.name} x${line.qty}`).join(", "),
    total: bill.total,
    status: "Received"
  };

  orders.unshift(order);
  renderHistory();

  confirmBody.innerHTML = `
    <p class="mb-1">Your order <strong>${order.id}</strong> is placed.</p>
    <p class="mb-0">Pickup at ${pickupInput.value}. Total paid: ${formatRupees(order.total)}.</p>`;
  confirmCard.classList.remove("d-none");

  startTracking(order);

  cart = [];
  refresh();
});

// Start up
renderHistory();
refresh();
