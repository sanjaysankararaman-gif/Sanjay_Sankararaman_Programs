// Problem 9: Dynamic Menu with arrays, map, filter, sort, every and some.
// Needs menu-data.js (menuItems) loaded first.

const menuGrid = document.getElementById("menuGrid");
const searchInput = document.getElementById("searchInput");
const statsList = document.getElementById("stats");
const categoryButtons = document.querySelectorAll("[data-category]");
const sortButtons = document.querySelectorAll("[data-sort]");

let activeCategory = "all";
let searchText = "";
let sortOrder = "none";

const capitalise = (text) => text.charAt(0).toUpperCase() + text.slice(1);
const imageUrl = (item) =>
  `https://placehold.co/400x240/${item.color}/333333?text=${item.name.replace(/ /g, "+")}`;

// Build cards from the array with map() and template literals
function renderCards(items) {
  if (items.length === 0) {
    menuGrid.innerHTML = `<p class="text-muted">No items match your search.</p>`;
    return;
  }

  menuGrid.innerHTML = items
    .map((item) => `
      <div class="col">
        <div class="card h-100 shadow-sm ${item.veg ? "veg-card" : "nonveg-card"}">
          <img src="${imageUrl(item)}" class="card-img-top menu-img" alt="${item.name}">
          <div class="card-body">
            <h5 class="card-title">${item.name}</h5>
            <p class="card-text small text-muted mb-0">${capitalise(item.category)} &middot; ${item.veg ? "Veg" : "Non-veg"}</p>
          </div>
          <div class="card-footer bg-white d-flex justify-content-between align-items-center">
            <span class="fs-5 fw-bold text-primary">&#8377;${item.price}</span>
            <a class="btn btn-sm btn-success" href="order.html">Order</a>
          </div>
        </div>
      </div>`)
    .join("");
}

// Filter by category and search text, then sort a COPY of the array
function getVisibleItems() {
  let items = menuItems
    .filter((item) => activeCategory === "all" || item.category === activeCategory)
    .filter((item) => item.name.toLowerCase().includes(searchText.toLowerCase()));

  if (sortOrder !== "none") {
    items = [...items].sort((a, b) =>
      sortOrder === "asc" ? a.price - b.price : b.price - a.price
    );
  }
  return items;
}

function refreshGrid() {
  renderCards(getVisibleItems());
}

// Category buttons: filter and highlight the active one
categoryButtons.forEach(function (button) {
  button.addEventListener("click", function () {
    activeCategory = button.dataset.category;
    categoryButtons.forEach(function (other) {
      const isActive = other === button;
      other.classList.toggle("btn-primary", isActive);
      other.classList.toggle("btn-outline-secondary", !isActive);
    });
    refreshGrid();
  });
});

// Search box: filter as the user types
searchInput.addEventListener("input", function () {
  searchText = searchInput.value.trim();
  refreshGrid();
});

// Sort buttons
sortButtons.forEach(function (button) {
  button.addEventListener("click", function () {
    sortOrder = button.dataset.sort;
    refreshGrid();
  });
});

// Statistics for the whole menu, using reduce, filter, every and some
function renderStats() {
  const cheapest = menuItems.reduce((min, item) => (item.price < min.price ? item : min));
  const costliest = menuItems.reduce((max, item) => (item.price > max.price ? item : max));
  const average = menuItems.reduce((sum, item) => sum + item.price, 0) / menuItems.length;
  const vegCount = menuItems.filter((item) => item.veg).length;
  const allUnder200 = menuItems.every((item) => item.price < 200);
  const hasNonVeg = menuItems.some((item) => !item.veg);

  const lines = [
    `Cheapest: ${cheapest.name} (&#8377;${cheapest.price})`,
    `Costliest: ${costliest.name} (&#8377;${costliest.price})`,
    `Average price: &#8377;${average.toFixed(2)}`,
    `Veg items: ${vegCount} of ${menuItems.length}`,
    `Every item under &#8377;200: ${allUnder200 ? "Yes" : "No"}`,
    `Contains non-veg items: ${hasNonVeg ? "Yes" : "No"}`
  ];

  statsList.innerHTML = lines
    .map((line) => `<li class="list-group-item">${line}</li>`)
    .join("");
}

// Start up
refreshGrid();
renderStats();