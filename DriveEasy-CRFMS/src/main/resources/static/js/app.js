let currentUser = null;
let branchesCache = [];
let categoriesCache = [];
let selectedVehicle = null;
let charts = {};

async function api(url, method = 'GET', body = null) {
    const opts = { method, headers: {} };
    if (body instanceof FormData) {
        opts.body = body;
    } else if (body !== null) {
        opts.headers['Content-Type'] = 'application/json';
        opts.body = JSON.stringify(body);
    }
    const res = await fetch(url, opts);
    const ct = res.headers.get('content-type') || '';
    const data = ct.includes('application/json') ? await res.json() : await res.text();
    if (!res.ok) {
        throw new Error(data.error || data || 'Request failed');
    }
    return data;
}

function showToast(msg, type = 'success') {
    const area = document.getElementById('toastArea');
    area.innerHTML = `<div class="alert alert-${type} alert-dismissible fade show shadow-sm" role="alert">
        ${msg}<button type="button" class="btn-close" data-bs-dismiss="alert"></button></div>`;
    setTimeout(() => { area.innerHTML = ''; }, 5500);
}

function fillDemo(email) {
    document.getElementById('loginEmail').value = email;
    document.getElementById('loginPassword').value = 'pass123';
}

document.getElementById('loginForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const errEl = document.getElementById('authAlert');
    errEl.classList.add('d-none');
    try {
        await api('/api/auth/login', 'POST', {
            email: document.getElementById('loginEmail').value,
            password: document.getElementById('loginPassword').value
        });
        await initSession();
    } catch (err) {
        errEl.textContent = err.message;
        errEl.classList.remove('d-none');
    }
});

document.getElementById('signupForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const errEl = document.getElementById('authAlert');
    errEl.classList.add('d-none');
    try {
        await api('/api/auth/signup', 'POST', {
            name: document.getElementById('suName').value,
            phone: document.getElementById('suPhone').value,
            email: document.getElementById('suEmail').value,
            password: document.getElementById('suPassword').value,
            cnicNo: document.getElementById('suCnic').value,
            dateOfBirth: document.getElementById('suDob').value,
            licenseNo: document.getElementById('suLicense').value,
            licenseExpiryDate: document.getElementById('suLicExp').value
        });
        await initSession();
    } catch (err) {
        errEl.textContent = err.message;
        errEl.classList.remove('d-none');
    }
});

async function logout() {
    await api('/api/auth/logout', 'POST');
    currentUser = null;
    document.getElementById('appSection').classList.add('d-none');
    document.getElementById('authSection').classList.remove('d-none');
}

async function initSession() {
    const me = await api('/api/auth/me');
    if (!me.authenticated) {
        document.getElementById('authSection').classList.remove('d-none');
        document.getElementById('appSection').classList.add('d-none');
        return;
    }
    currentUser = me.user;
    branchesCache = await api('/api/branches');
    categoriesCache = await api('/api/categories');

    document.getElementById('authSection').classList.add('d-none');
    document.getElementById('appSection').classList.remove('d-none');
    document.getElementById('sidebarRoleBadge').textContent = currentUser.role.replace('_', ' ');
    document.getElementById('sidebarUserName').textContent = currentUser.name;
    document.getElementById('sidebarUserEmail').textContent = currentUser.email;

    const badge = document.getElementById('notifBadge');
    if (me.unreadNotifications > 0) {
        badge.textContent = me.unreadNotifications;
        badge.classList.remove('d-none');
    } else {
        badge.classList.add('d-none');
    }

    buildSidebar(currentUser.role);
    const defaultView = getDefaultView(currentUser.role);
    switchView(defaultView);
}

function getDefaultView(role) {
    if (role === 'CUSTOMER') return 'search';
    if (role === 'DRIVER') return 'trips';
    if (role === 'BRANCH_STAFF') return 'bookings';
    return 'dashboard';
}

function buildSidebar(role) {
    const menus = {
        CUSTOMER: [
            ['search', 'bi-search', 'Search & Book Car'],
            ['bookings', 'bi-calendar2-check', 'My Bookings'],
            ['documents', 'bi-person-vcard', 'CNIC & License'],
            ['feedback', 'bi-star', 'Ratings & Complaints'],
            ['notifications', 'bi-bell', 'Notifications']
        ],
        BRANCH_STAFF: [
            ['bookings', 'bi-clipboard-check', 'Bookings / Pickup / Return'],
            ['documents', 'bi-shield-check', 'Customer Verification'],
            ['trips', 'bi-person-badge', 'Driver Assignments'],
            ['feedback', 'bi-chat-left-text', 'Complaints'],
            ['dashboard', 'bi-bar-chart', 'Branch Overview'],
            ['notifications', 'bi-bell', 'Notifications']
        ],
        DRIVER: [
            ['trips', 'bi-geo-alt', 'My Assigned Trips'],
            ['notifications', 'bi-bell', 'Notifications']
        ],
        FLEET_MANAGER: [
            ['dashboard', 'bi-speedometer2', 'Fleet Dashboard & Reports'],
            ['fleet', 'bi-car-front', 'Fleet Management'],
            ['maintenance', 'bi-wrench-adjustable', 'Maintenance & Alerts'],
            ['bookings', 'bi-calendar2-week', 'All Rentals'],
            ['notifications', 'bi-bell', 'Notifications']
        ],
        ADMIN: [
            ['dashboard', 'bi-speedometer2', 'Executive Dashboard'],
            ['adminBranches', 'bi-building', 'Branches'],
            ['adminUsers', 'bi-people', 'User Accounts'],
            ['adminRates', 'bi-cash-coin', 'Categories & Rates'],
            ['fleet', 'bi-car-front', 'Fleet Management'],
            ['bookings', 'bi-clipboard-data', 'All Bookings'],
            ['documents', 'bi-shield-check', 'Verifications'],
            ['maintenance', 'bi-wrench', 'Maintenance'],
            ['feedback', 'bi-chat-dots', 'Feedback & Complaints'],
            ['notifications', 'bi-bell', 'Notifications']
        ]
    };

    const nav = document.getElementById('sidebarNav');
    nav.innerHTML = (menus[role] || []).map(([id, icon, label]) =>
        `<a class="nav-link" id="nav-${id}" onclick="switchView('${id}')"><i class="bi ${icon}"></i> ${label}</a>`
    ).join('');
}

async function switchView(view) {
    document.querySelectorAll('#sidebarNav .nav-link').forEach(el => el.classList.remove('active'));
    const activeLink = document.getElementById('nav-' + view);
    if (activeLink) activeLink.classList.add('active');

    const titles = {
        dashboard: 'Analytics Dashboard & Exportable Reports',
        search: 'Search & Book a Vehicle',
        bookings: 'Rentals, Pickup & Return Management',
        documents: 'Customer CNIC & Driving License Verification',
        fleet: 'Fleet Management & Live GPS',
        maintenance: 'Maintenance Schedules & Service Alerts',
        trips: 'Driver Trips & Dispatch',
        feedback: 'Customer Ratings & Complaints',
        notifications: 'In-App Notifications & Alerts',
        adminBranches: 'Admin: Manage Branches',
        adminUsers: 'Admin: Manage User Accounts',
        adminRates: 'Admin: Vehicle Categories & Rental Rates'
    };
    document.getElementById('pageTitle').textContent = titles[view] || 'DriveEasy';

    const c = document.getElementById('viewContainer');
    c.innerHTML = '<div class="text-center py-5"><div class="spinner-border text-warning"></div></div>';

    try {
        if (view === 'dashboard') await renderDashboard(c);
        else if (view === 'search') await renderSearch(c);
        else if (view === 'bookings') await renderBookings(c);
        else if (view === 'documents') await renderDocuments(c);
        else if (view === 'fleet') await renderFleet(c);
        else if (view === 'maintenance') await renderMaintenance(c);
        else if (view === 'trips') await renderTrips(c);
        else if (view === 'feedback') await renderFeedback(c);
        else if (view === 'notifications') await renderNotifications(c);
        else if (view === 'adminBranches') await renderAdminBranches(c);
        else if (view === 'adminUsers') await renderAdminUsers(c);
        else if (view === 'adminRates') await renderAdminRates(c);
    } catch (err) {
        c.innerHTML = `<div class="alert alert-danger">${err.message}</div>`;
    }
}

// ==================== 12. DASHBOARD & CSV EXPORTS ====================
async function renderDashboard(c) {
    const d = await api('/api/reports/dashboard');
    const canExport = currentUser.role === 'ADMIN' || currentUser.role === 'FLEET_MANAGER';
    c.innerHTML = `
        <div class="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
            <div class="text-muted small">Real-time metrics across all ${branchesCache.length} DriveEasy branches</div>
            ${canExport ? `<div class="d-flex gap-2">
                <a href="/api/reports/export/revenue" class="btn btn-sm btn-dark"><i class="bi bi-download"></i> Export Revenue CSV</a>
                <a href="/api/reports/export/fleet" class="btn btn-sm btn-outline-dark"><i class="bi bi-download"></i> Export Fleet CSV</a>
            </div>` : ''}
        </div>
        <div class="row g-3 mb-4">
            <div class="col-md-3"><div class="card kpi-card p-3"><div class="text-muted small">Total Invoiced Revenue</div><h4 class="fw-bold text-success mb-0">PKR ${Number(d.totalRevenue).toLocaleString()}</h4></div></div>
            <div class="col-md-3"><div class="card kpi-card p-3"><div class="text-muted small">Active / Late Rentals</div><h4 class="fw-bold mb-0">${d.activeRentals} <span class="text-danger fs-6">(${d.lateRentals} Late)</span></h4></div></div>
            <div class="col-md-3"><div class="card kpi-card p-3"><div class="text-muted small">Fleet Utilization</div><h4 class="fw-bold text-primary mb-0">${d.fleetUtilizationPct}% <small class="text-muted fs-6">(${d.totalVehicles} cars)</small></h4></div></div>
            <div class="col-md-3"><div class="card kpi-card p-3"><div class="text-muted small">Pending Maintenance</div><h4 class="fw-bold text-warning mb-0">${d.pendingMaintenanceCount}</h4></div></div>
        </div>
        <div class="row g-3 mb-4">
            <div class="col-lg-8"><div class="card kpi-card p-3"><h6 class="fw-bold mb-3">Revenue per Branch (PKR)</h6><canvas id="revChart" height="120"></canvas></div></div>
            <div class="col-lg-4"><div class="card kpi-card p-3"><h6 class="fw-bold mb-3">Fleet Status Breakdown</h6><canvas id="statusChart" height="220"></canvas></div></div>
        </div>
        <div class="row g-3">
            <div class="col-md-6">
                <div class="card kpi-card p-3">
                    <h6 class="fw-bold mb-3">Most Rented Vehicles</h6>
                    <table class="table table-sm mb-0">
                        <thead><tr><th>Vehicle</th><th class="text-end">Total Rentals</th></tr></thead>
                        <tbody>${d.mostRentedVehicles.map(m => `<tr><td>${m.vehicle}</td><td class="text-end fw-bold">${m.rentals}</td></tr>`).join('') || '<tr><td colspan="2" class="text-muted">No rentals yet</td></tr>'}</tbody>
                    </table>
                </div>
            </div>
            <div class="col-md-6">
                <div class="card kpi-card p-3">
                    <h6 class="fw-bold mb-3">Pending Maintenance Queue</h6>
                    <table class="table table-sm mb-0">
                        <thead><tr><th>Plate</th><th>Service</th><th>Due Date</th><th>Status</th></tr></thead>
                        <tbody>${d.pendingMaintenance.map(m => `<tr><td>${m.vehicle.plateNo}</td><td>${m.serviceType}</td><td>${m.dueDate || '-'}</td><td><span class="badge-status status-${m.status}">${m.status}</span></td></tr>`).join('') || '<tr><td colspan="4" class="text-muted">All vehicles healthy</td></tr>'}</tbody>
                    </table>
                </div>
            </div>
        </div>
    `;

    Object.values(charts).forEach(ch => ch.destroy());
    charts.rev = new Chart(document.getElementById('revChart'), {
        type: 'bar',
        data: {
            labels: Object.keys(d.revenuePerBranch),
            datasets: [{ label: 'Revenue (PKR)', data: Object.values(d.revenuePerBranch), backgroundColor: '#0f172a', borderRadius: 6 }]
        }
    });
    charts.status = new Chart(document.getElementById('statusChart'), {
        type: 'doughnut',
        data: {
            labels: Object.keys(d.vehicleStatusBreakdown),
            datasets: [{ data: Object.values(d.vehicleStatusBreakdown), backgroundColor: ['#22c55e','#3b82f6','#f59e0b','#ef4444','#94a3b8'] }]
        }
    });
}

// ==================== 5. SEARCH & BOOKING ====================
async function renderSearch(c) {
    const today = new Date().toISOString().split('T')[0];
    const next = new Date(Date.now() + 2 * 86400000).toISOString().split('T')[0];
    const cities = [...new Set(branchesCache.map(b => b.city))];
    c.innerHTML = `
        <div class="card kpi-card p-3 mb-4">
            <div class="row g-2 align-items-end">
                <div class="col-md-2"><label class="form-label small fw-semibold">City</label>
                    <select id="sCity" class="form-select form-select-sm"><option value="">All Cities</option>${cities.map(ct => `<option>${ct}</option>`).join('')}</select></div>
                <div class="col-md-2"><label class="form-label small fw-semibold">Start Date</label><input type="date" id="sStart" class="form-control form-control-sm" value="${today}"></div>
                <div class="col-md-2"><label class="form-label small fw-semibold">End Date</label><input type="date" id="sEnd" class="form-control form-control-sm" value="${next}"></div>
                <div class="col-md-2"><label class="form-label small fw-semibold">Category</label>
                    <select id="sCat" class="form-select form-select-sm"><option value="ALL">All</option><option>ECONOMY</option><option>SEDAN</option><option>SUV</option><option>LUXURY</option><option>VAN</option></select></div>
                <div class="col-md-2"><label class="form-label small fw-semibold">Transmission</label>
                    <select id="sTrans" class="form-select form-select-sm"><option value="ALL">All</option><option>AUTOMATIC</option><option>MANUAL</option></select></div>
                <div class="col-md-1"><label class="form-label small fw-semibold">Max PKR</label><input type="number" id="sMax" class="form-control form-control-sm" placeholder="20000"></div>
                <div class="col-md-1"><button class="btn btn-warning btn-sm w-100 fw-semibold" onclick="runVehicleSearch()">Search</button></div>
            </div>
        </div>
        <div id="searchResults" class="row g-3"></div>
    `;
    await runVehicleSearch();
}

async function runVehicleSearch() {
    const params = new URLSearchParams({
        city: document.getElementById('sCity').value,
        startDate: document.getElementById('sStart').value,
        endDate: document.getElementById('sEnd').value,
        category: document.getElementById('sCat').value,
        transmission: document.getElementById('sTrans').value,
        maxPrice: document.getElementById('sMax').value
    });
    const cars = await api('/api/vehicles/search?' + params.toString());
    const box = document.getElementById('searchResults');
    if (!cars.length) {
        box.innerHTML = '<div class="col-12"><div class="alert alert-info">No vehicles available for the selected filters and dates.</div></div>';
        return;
    }
    box.innerHTML = cars.map(v => `
        <div class="col-md-6 col-lg-4">
            <div class="card vehicle-card h-100">
                <img src="${v.photoUrl || 'https://images.unsplash.com/photo-1549317661-bd32c8ce0db2?w=600'}" class="vehicle-img" alt="${v.model}">
                <div class="card-body d-flex flex-column">
                    <div class="d-flex justify-content-between align-items-start mb-1">
                        <span class="badge bg-dark">${v.category}</span>
                        <span class="badge-status status-${v.status}">${v.status}</span>
                    </div>
                    <h6 class="fw-bold mb-1">${v.make} ${v.model} (${v.modelYear})</h6>
                    <div class="small text-muted mb-2"><i class="bi bi-geo-alt"></i> ${v.branch ? v.branch.city + ' - ' + v.branch.name : ''} &bull; ${v.transmission} &bull; ${v.plateNo}</div>
                    <div class="mt-auto d-flex justify-content-between align-items-center pt-2 border-top">
                        <div><span class="fw-bold fs-5 text-dark">PKR ${Number(v.dailyRate).toLocaleString()}</span><small class="text-muted">/day</small></div>
                        <button class="btn btn-warning btn-sm fw-semibold" onclick='openBookingModal(${JSON.stringify(v)})'>Book Now</button>
                    </div>
                </div>
            </div>
        </div>
    `).join('');
}

function openBookingModal(v) {
    selectedVehicle = v;
    document.getElementById('bkVehicleId').value = v.id;
    document.getElementById('bkStartDate').value = document.getElementById('sStart').value;
    document.getElementById('bkEndDate').value = document.getElementById('sEnd').value;
    document.getElementById('bkNeedDriver').checked = false;
    document.getElementById('bkVehicleSummary').innerHTML = `<strong>${v.make} ${v.model}</strong> (${v.plateNo}) &bull; Category: <b>${v.category}</b> &bull; Pickup Branch: <b>${v.branch.city} - ${v.branch.name}</b>`;
    document.getElementById('bkReturnBranch').innerHTML = branchesCache.map(b =>
        `<option value="${b.id}" ${b.id === v.branch.id ? 'selected' : ''}>${b.city} - ${b.name}</option>`).join('');
    updateBookingEstimate();
    new bootstrap.Modal(document.getElementById('bookingModal')).show();
}

function updateBookingEstimate() {
    if (!selectedVehicle) return;
    const s = new Date(document.getElementById('bkStartDate').value);
    const e = new Date(document.getElementById('bkEndDate').value);
    const days = Math.max(1, Math.round((e - s) / 86400000));
    const cfg = categoriesCache.find(x => x.categoryName === selectedVehicle.category) || { extraCategoryFee: 0, securityDeposit: 10000, driverDailyCharge: 2500, oneWayDropoffFee: 3000 };
    const base = days * selectedVehicle.dailyRate + cfg.extraCategoryFee;
    const driver = document.getElementById('bkNeedDriver').checked ? days * cfg.driverDailyCharge : 0;
    const retId = Number(document.getElementById('bkReturnBranch').value);
    const oneWay = retId !== selectedVehicle.branch.id ? cfg.oneWayDropoffFee : 0;
    document.getElementById('bkPriceBreakdown').innerHTML = `
        <div class="d-flex justify-content-between small"><span>Polymorphic Base Rent (${days} days + category fee):</span><strong>PKR ${base.toLocaleString()}</strong></div>
        <div class="d-flex justify-content-between small"><span>Driver Charges:</span><strong>PKR ${driver.toLocaleString()}</strong></div>
        <div class="d-flex justify-content-between small"><span>Different Return Branch Fee:</span><strong>PKR ${oneWay.toLocaleString()}</strong></div>
        <hr class="my-1">
        <div class="d-flex justify-content-between"><span>Estimated Rental Total:</span><strong>PKR ${(base + driver + oneWay).toLocaleString()}</strong></div>
        <div class="d-flex justify-content-between text-primary small"><span>Refundable Security Deposit Due Now:</span><strong>PKR ${cfg.securityDeposit.toLocaleString()}</strong></div>
    `;
}

async function submitBooking() {
    try {
        const res = await api('/api/bookings', 'POST', {
            vehicleId: document.getElementById('bkVehicleId').value,
            startDate: document.getElementById('bkStartDate').value,
            endDate: document.getElementById('bkEndDate').value,
            returnBranchId: document.getElementById('bkReturnBranch').value,
            needDriver: document.getElementById('bkNeedDriver').checked,
            paymentMethod: document.getElementById('bkPaymentMethod').value
        });
        bootstrap.Modal.getInstance(document.getElementById('bookingModal')).hide();
        showToast(`Booking #${res.booking.id} confirmed! Deposit TXN: ${res.payment.transactionRef}. Please sign your Digital Agreement in My Bookings.`);
        switchView('bookings');
    } catch (err) {
        showToast(err.message, 'danger');
    }
}

// ==================== 6, 7, 8. BOOKINGS, PICKUP, RETURN, INVOICE ====================
async function renderBookings(c) {
    const bookings = await api('/api/bookings');
    const isStaff = currentUser.role === 'BRANCH_STAFF' || currentUser.role === 'ADMIN';
    c.innerHTML = `
        <div class="card kpi-card p-3">
            <div class="table-responsive">
                <table class="table table-hover align-middle small">
                    <thead class="table-light">
                        <tr><th>#</th><th>Customer</th><th>Vehicle</th><th>Dates</th><th>Branches</th><th>Driver</th><th>Est. Rent / Deposit</th><th>Status</th><th>Actions</th></tr>
                    </thead>
                    <tbody>
                        ${bookings.map(b => `<tr>
                            <td class="fw-bold">#${b.id}</td>
                            <td>${b.customer.name}<br><span class="text-muted">${b.customer.phone}</span></td>
                            <td>${b.vehicle.make} ${b.vehicle.model}<br><span class="badge bg-secondary">${b.vehicle.plateNo}</span></td>
                            <td>${b.startDate} &rarr; ${b.endDate}</td>
                            <td>${b.pickupBranch.city} &rarr; ${b.returnBranch.city}</td>
                            <td>${b.driver ? b.driver.name : (b.needDriver ? '<span class="text-warning fw-semibold">Needs Driver</span>' : 'Self-Drive')}</td>
                            <td>PKR ${Number(b.estimatedRent).toLocaleString()}<br><span class="text-muted">Dep: ${Number(b.securityDepositPaid).toLocaleString()}</span></td>
                            <td><span class="badge-status status-${b.status}">${b.status}</span></td>
                            <td class="d-flex flex-wrap gap-1">
                                <button class="btn btn-outline-dark btn-sm" onclick="openAgreement(${b.id})">Agreement</button>
                                ${isStaff && b.status === 'CONFIRMED' ? `<button class="btn btn-primary btn-sm" onclick="openPickup(${b.id}, ${b.vehicle.mileageKm})">Pickup</button>` : ''}
                                ${isStaff && (b.status === 'ACTIVE' || b.status === 'LATE') ? `<button class="btn btn-success btn-sm" onclick="openReturn(${b.id}, ${b.vehicle.mileageKm})">Return & Bill</button>` : ''}
                                ${isStaff && b.needDriver && b.status !== 'COMPLETED' && b.status !== 'CANCELLED' ? `<button class="btn btn-outline-primary btn-sm" onclick="promptAssignDriver(${b.id}, '${b.startDate}', '${b.endDate}')">Assign Driver</button>` : ''}
                                ${b.status === 'COMPLETED' ? `<button class="btn btn-warning btn-sm" onclick="viewInvoice(${b.id})">Invoice</button>` : ''}
                                ${(b.status === 'PENDING' || b.status === 'CONFIRMED') ? `<button class="btn btn-outline-danger btn-sm" onclick="cancelBooking(${b.id})">Cancel</button>` : ''}
                            </td>
                        </tr>`).join('') || '<tr><td colspan="9" class="text-center text-muted py-4">No bookings found.</td></tr>'}
                    </tbody>
                </table>
            </div>
        </div>
    `;
}

async function openAgreement(bookingId) {
    try {
        const ag = await api(`/api/bookings/${bookingId}/agreement`);
        document.getElementById('agBookingId').value = bookingId;
        document.getElementById('agTerms').textContent = ag.termsText;
        document.getElementById('agSignature').value = currentUser.name;
        if (ag.signed) {
            document.getElementById('agStatusBadge').innerHTML = `<div class="alert alert-success py-2 small mb-0">Signed digitally by <b>${ag.customerSignature}</b> at ${ag.signedAt}</div>`;
            document.getElementById('agSignControls').classList.add('d-none');
            document.getElementById('agSignBtn').classList.add('d-none');
        } else {
            document.getElementById('agStatusBadge').innerHTML = `<div class="alert alert-warning py-2 small mb-0">Pending customer signature</div>`;
            document.getElementById('agSignControls').classList.remove('d-none');
            document.getElementById('agSignBtn').classList.remove('d-none');
        }
        new bootstrap.Modal(document.getElementById('agreementModal')).show();
    } catch (err) { showToast(err.message, 'danger'); }
}

async function signAgreement() {
    const bid = document.getElementById('agBookingId').value;
    try {
        await api(`/api/bookings/${bid}/agreement/sign`, 'POST', { signature: document.getElementById('agSignature').value });
        bootstrap.Modal.getInstance(document.getElementById('agreementModal')).hide();
        showToast('Digital Rental Agreement signed! Ready for vehicle pickup.');
    } catch (err) { showToast(err.message, 'danger'); }
}

function openPickup(bookingId, currentKm) {
    document.getElementById('pkBookingId').value = bookingId;
    document.getElementById('pkOdometer').value = currentKm;
    new bootstrap.Modal(document.getElementById('pickupModal')).show();
}

async function uploadOptionalFile(inputId) {
    const fileInput = document.getElementById(inputId);
    if (!fileInput || !fileInput.files.length) return '';
    const fd = new FormData();
    fd.append('file', fileInput.files[0]);
    const res = await api('/api/upload', 'POST', fd);
    return res.url;
}

async function submitPickup() {
    try {
        const bid = document.getElementById('pkBookingId').value;
        const photoUrl = await uploadOptionalFile('pkPhotoFile');
        await api(`/api/bookings/${bid}/pickup`, 'POST', {
            fuelLevel: document.getElementById('pkFuel').value,
            odometerKm: document.getElementById('pkOdometer').value,
            photoUrl,
            conditionNotes: document.getElementById('pkNotes').value
        });
        bootstrap.Modal.getInstance(document.getElementById('pickupModal')).hide();
        showToast('Pickup recorded! Booking is now ACTIVE and vehicle is RENTED.');
        switchView('bookings');
    } catch (err) { showToast(err.message, 'danger'); }
}

function openReturn(bookingId, currentKm) {
    document.getElementById('rtBookingId').value = bookingId;
    document.getElementById('rtOdometer').value = currentKm + 150;
    new bootstrap.Modal(document.getElementById('returnModal')).show();
}

async function submitReturn() {
    try {
        const bid = document.getElementById('rtBookingId').value;
        const photoUrl = await uploadOptionalFile('rtPhotoFile');
        const res = await api(`/api/bookings/${bid}/return`, 'POST', {
            fuelLevel: document.getElementById('rtFuel').value,
            odometerKm: document.getElementById('rtOdometer').value,
            lateHours: document.getElementById('rtLateHours').value,
            damageCost: document.getElementById('rtDamage').value,
            photoUrl,
            conditionNotes: document.getElementById('rtNotes').value
        });
        bootstrap.Modal.getInstance(document.getElementById('returnModal')).hide();
        showToast(`Return completed! Invoice ${res.invoice.invoiceNumber} generated.`);
        renderInvoiceModal(res.invoice);
        switchView('bookings');
    } catch (err) { showToast(err.message, 'danger'); }
}

async function viewInvoice(bookingId) {
    try {
        const inv = await api(`/api/bookings/${bookingId}/invoice`);
        renderInvoiceModal(inv);
    } catch (err) { showToast(err.message, 'danger'); }
}

function renderInvoiceModal(inv) {
    document.getElementById('invoicePrintArea').innerHTML = `
        <div class="d-flex justify-content-between border-bottom pb-3 mb-3">
            <div><h4 class="fw-bold mb-0">DriveEasy Rentals</h4><small class="text-muted">Official Rental Billing Invoice</small></div>
            <div class="text-end"><div class="fw-bold">${inv.invoiceNumber}</div><small class="text-muted">Booking #${inv.booking.id}</small></div>
        </div>
        <div class="row small mb-3">
            <div class="col-6"><strong>Customer:</strong> ${inv.booking.customer.name}<br><strong>CNIC:</strong> ${inv.booking.customer.cnicNo || 'N/A'}</div>
            <div class="col-6 text-end"><strong>Vehicle:</strong> ${inv.booking.vehicle.make} ${inv.booking.vehicle.model} (${inv.booking.vehicle.plateNo})<br><strong>Rental Days:</strong> ${inv.rentalDays}</div>
        </div>
        <table class="table table-bordered table-sm small">
            <tr><td>Polymorphic Base Rent (${inv.booking.vehicle.category})</td><td class="text-end">PKR ${Number(inv.baseRent).toLocaleString()}</td></tr>
            <tr><td>Driver Charges</td><td class="text-end">PKR ${Number(inv.driverCharges).toLocaleString()}</td></tr>
            <tr><td>Different Return Branch (One-Way) Fee</td><td class="text-end">PKR ${Number(inv.oneWayFee).toLocaleString()}</td></tr>
            <tr><td>Late Return Fine (${inv.lateHours} hrs)</td><td class="text-end">PKR ${Number(inv.lateFine).toLocaleString()}</td></tr>
            <tr><td>Fuel Shortfall Charge</td><td class="text-end">PKR ${Number(inv.fuelShortfallCharge).toLocaleString()}</td></tr>
            <tr><td>Extra Mileage Charge (${inv.extraKm} extra km)</td><td class="text-end">PKR ${Number(inv.extraMileageCharge).toLocaleString()}</td></tr>
            <tr><td>Damage Charges</td><td class="text-end">PKR ${Number(inv.damageCharge).toLocaleString()}</td></tr>
            <tr class="table-light fw-bold"><td>Gross Total</td><td class="text-end">PKR ${Number(inv.grossTotal).toLocaleString()}</td></tr>
            <tr><td>Less: Security Deposit Applied</td><td class="text-end text-success">- PKR ${Number(inv.depositApplied).toLocaleString()}</td></tr>
            <tr class="table-success fw-bold"><td>Refund to Customer</td><td class="text-end">PKR ${Number(inv.refundAmount).toLocaleString()}</td></tr>
            <tr class="table-warning fw-bold"><td>Net Balance Due</td><td class="text-end">PKR ${Number(inv.balanceDue).toLocaleString()}</td></tr>
        </table>
    `;
    new bootstrap.Modal(document.getElementById('invoiceModal')).show();
}

async function cancelBooking(id) {
    if (!confirm('Cancel this booking and refund security deposit?')) return;
    try {
        await api(`/api/bookings/${id}/cancel`, 'POST');
        showToast('Booking cancelled and security deposit refunded.');
        switchView('bookings');
    } catch (err) { showToast(err.message, 'danger'); }
}

async function promptAssignDriver(bookingId, startDate, endDate) {
    const drivers = await api(`/api/drivers/available?startDate=${startDate}&endDate=${endDate}`);
    if (!drivers.length) return showToast('No drivers available for these dates.', 'warning');
    const list = drivers.map(d => `${d.id}: ${d.name} (${d.branch ? d.branch.city : ''})`).join('\n');
    const chosen = prompt('Enter Driver ID to assign:\n' + list, drivers[0].id);
    if (!chosen) return;
    try {
        await api(`/api/bookings/${bookingId}/assign-driver`, 'POST', { driverId: Number(chosen) });
        showToast('Driver assigned successfully!');
        switchView('bookings');
    } catch (err) { showToast(err.message, 'danger'); }
}

// ==================== 3. DOCUMENTS & CUSTOMER VERIFICATION ====================
async function renderDocuments(c) {
    const docs = await api('/api/documents');
    const isCustomer = currentUser.role === 'CUSTOMER';
    c.innerHTML = `
        ${isCustomer ? `
        <div class="card kpi-card p-3 mb-4">
            <h6 class="fw-bold mb-3">Upload CNIC or Driving License for Verification</h6>
            <div class="row g-2">
                <div class="col-md-3"><select id="docType" class="form-select form-select-sm"><option value="CNIC">CNIC</option><option value="DRIVING_LICENSE">DRIVING_LICENSE</option></select></div>
                <div class="col-md-3"><input id="docNum" class="form-control form-control-sm" placeholder="Document Number"></div>
                <div class="col-md-2"><input type="date" id="docExp" class="form-control form-control-sm" title="Expiry Date"></div>
                <div class="col-md-2"><input type="file" id="docFile" class="form-control form-control-sm"></div>
                <div class="col-md-2"><button class="btn btn-warning btn-sm w-100 fw-semibold" onclick="uploadDoc()">Upload</button></div>
            </div>
        </div>` : ''}
        <div class="card kpi-card p-3">
            <h6 class="fw-bold mb-3">Submitted Verification Documents</h6>
            <table class="table table-sm align-middle small">
                <thead><tr><th>Customer</th><th>Type</th><th>Number</th><th>Expiry</th><th>File</th><th>Status</th><th>Actions</th></tr></thead>
                <tbody>
                    ${docs.map(d => `<tr>
                        <td>${d.customer.name} ${d.customer.blacklisted ? '<span class="badge bg-danger">BLACKLISTED</span>' : ''}</td>
                        <td>${d.documentType}</td>
                        <td>${d.documentNumber}</td>
                        <td>${d.expiryDate || '-'}</td>
                        <td>${d.filePath ? `<a href="${d.filePath}" target="_blank">View File</a>` : 'N/A'}</td>
                        <td><span class="badge-status status-${d.status}">${d.status}</span></td>
                        <td class="d-flex gap-1">
                            ${!isCustomer ? `
                                <button class="btn btn-success btn-sm" onclick="reviewDoc(${d.id}, 'APPROVED')">Approve</button>
                                <button class="btn btn-danger btn-sm" onclick="reviewDoc(${d.id}, 'REJECTED')">Reject</button>
                                <button class="btn btn-outline-dark btn-sm" onclick="toggleBlacklist(${d.customer.id}, ${!d.customer.blacklisted})">${d.customer.blacklisted ? 'Unblacklist' : 'Blacklist'}</button>
                            ` : (d.staffRemarks || '-')}
                        </td>
                    </tr>`).join('') || '<tr><td colspan="7" class="text-muted text-center">No documents uploaded yet.</td></tr>'}
                </tbody>
            </table>
        </div>
    `;
}

async function uploadDoc() {
    try {
        const filePath = await uploadOptionalFile('docFile');
        await api('/api/documents', 'POST', {
            documentType: document.getElementById('docType').value,
            documentNumber: document.getElementById('docNum').value,
            expiryDate: document.getElementById('docExp').value,
            filePath
        });
        showToast('Document uploaded for Branch Staff review.');
        switchView('documents');
    } catch (err) { showToast(err.message, 'danger'); }
}

async function reviewDoc(id, status) {
    const remarks = prompt('Remarks (optional):', status === 'APPROVED' ? 'Verified' : 'Blurry or invalid');
    try {
        await api(`/api/documents/${id}/review`, 'PATCH', { status, remarks: remarks || '' });
        showToast(`Document ${status}.`);
        switchView('documents');
    } catch (err) { showToast(err.message, 'danger'); }
}

async function toggleBlacklist(customerId, blacklisted) {
    const reason = blacklisted ? prompt('Reason for blacklisting customer:', 'Unpaid damages / policy violation') : '';
    try {
        await api(`/api/customers/${customerId}/blacklist`, 'PATCH', { blacklisted, reason: reason || '' });
        showToast(blacklisted ? 'Customer blacklisted.' : 'Customer removed from blacklist.');
        switchView('documents');
    } catch (err) { showToast(err.message, 'danger'); }
}

// ==================== 4. FLEET MANAGEMENT ====================
async function renderFleet(c) {
    const vehicles = await api('/api/vehicles');
    c.innerHTML = `
        <div class="card kpi-card p-3 mb-4">
            <h6 class="fw-bold mb-3">Add New Vehicle to Fleet</h6>
            <div class="row g-2">
                <div class="col-md-2"><select id="fvCat" class="form-select form-select-sm"><option>ECONOMY</option><option>SEDAN</option><option>SUV</option><option>LUXURY</option><option>VAN</option></select></div>
                <div class="col-md-2"><input id="fvPlate" class="form-control form-control-sm" placeholder="Plate (e.g. PEW-555)"></div>
                <div class="col-md-2"><input id="fvMake" class="form-control form-control-sm" placeholder="Make (Toyota)"></div>
                <div class="col-md-2"><input id="fvModel" class="form-control form-control-sm" placeholder="Model (Corolla)"></div>
                <div class="col-md-2"><select id="fvTrans" class="form-select form-select-sm"><option>AUTOMATIC</option><option>MANUAL</option></select></div>
                <div class="col-md-2"><input type="number" id="fvRate" class="form-control form-control-sm" placeholder="Rate PKR" value="5000"></div>
                <div class="col-md-3"><select id="fvBranch" class="form-select form-select-sm">${branchesCache.map(b => `<option value="${b.id}">${b.city} - ${b.name}</option>`).join('')}</select></div>
                <div class="col-md-3"><input type="number" id="fvKm" class="form-control form-control-sm" placeholder="Mileage km" value="10000"></div>
                <div class="col-md-4"><input id="fvPhoto" class="form-control form-control-sm" placeholder="Photo URL (optional)"></div>
                <div class="col-md-2"><button class="btn btn-dark btn-sm w-100" onclick="addVehicle()">+ Add Car</button></div>
            </div>
        </div>
        <div class="card kpi-card p-3">
            <table class="table table-sm align-middle small">
                <thead><tr><th>Plate</th><th>Vehicle</th><th>Category</th><th>Branch</th><th>Rate/Day</th><th>Odometer</th><th>Status</th><th>Actions</th></tr></thead>
                <tbody>
                    ${vehicles.map(v => `<tr>
                        <td class="fw-bold">${v.plateNo}</td>
                        <td>${v.make} ${v.model} (${v.transmission})</td>
                        <td><span class="badge bg-dark">${v.category}</span></td>
                        <td>${v.branch ? v.branch.city : '-'}</td>
                        <td>PKR ${Number(v.dailyRate).toLocaleString()}</td>
                        <td>${v.mileageKm} km (${v.fuelLevel}%)</td>
                        <td><span class="badge-status status-${v.status}">${v.status}</span></td>
                        <td class="d-flex gap-1">
                            <button class="btn btn-outline-info btn-sm" onclick="checkGps(${v.id})"><i class="bi bi-geo-alt"></i> GPS</button>
                            <button class="btn btn-outline-secondary btn-sm" onclick="editVehicleRate(${v.id}, ${v.dailyRate})">Edit Rate</button>
                            <button class="btn btn-outline-danger btn-sm" onclick="deleteVehicle(${v.id})">Remove</button>
                        </td>
                    </tr>`).join('')}
                </tbody>
            </table>
        </div>
    `;
}

async function addVehicle() {
    try {
        await api('/api/fleet/vehicles', 'POST', {
            category: document.getElementById('fvCat').value,
            plateNo: document.getElementById('fvPlate').value,
            make: document.getElementById('fvMake').value,
            model: document.getElementById('fvModel').value,
            transmission: document.getElementById('fvTrans').value,
            dailyRate: document.getElementById('fvRate').value,
            branchId: document.getElementById('fvBranch').value,
            mileageKm: document.getElementById('fvKm').value,
            photoUrl: document.getElementById('fvPhoto').value || undefined
        });
        showToast('Vehicle added to fleet.');
        switchView('fleet');
    } catch (err) { showToast(err.message, 'danger'); }
}

async function editVehicleRate(id, currentRate) {
    const rate = prompt('Enter new daily rate (PKR):', currentRate);
    if (!rate) return;
    await api(`/api/fleet/vehicles/${id}`, 'PUT', { dailyRate: Number(rate) });
    showToast('Vehicle rate updated.');
    switchView('fleet');
}

async function deleteVehicle(id) {
    if (!confirm('Remove this vehicle from fleet?')) return;
    try {
        await api(`/api/fleet/vehicles/${id}`, 'DELETE');
        showToast('Vehicle removed.');
        switchView('fleet');
    } catch (err) { showToast(err.message, 'danger'); }
}

async function checkGps(id) {
    const loc = await api(`/api/vehicles/${id}/gps`);
    showToast(`GPS Tracker [${loc.plateNo}]: Lat ${loc.lat.toFixed(4)}, Lng ${loc.lng.toFixed(4)} (${loc.branchCity}) - Status: ${loc.status}`, 'info');
}

// ==================== 9. MAINTENANCE ====================
async function renderMaintenance(c) {
    const [records, vehicles] = await Promise.all([api('/api/maintenance'), api('/api/vehicles')]);
    c.innerHTML = `
        <div class="card kpi-card p-3 mb-4">
            <h6 class="fw-bold mb-3">Schedule Vehicle Maintenance (By Date or Kilometres)</h6>
            <div class="row g-2">
                <div class="col-md-3"><select id="mVeh" class="form-select form-select-sm">${vehicles.map(v => `<option value="${v.id}">${v.plateNo} - ${v.make} ${v.model} (${v.mileageKm} km)</option>`).join('')}</select></div>
                <div class="col-md-2"><input id="mType" class="form-control form-control-sm" placeholder="Service Type" value="Oil & Filter Service"></div>
                <div class="col-md-2"><input type="date" id="mDate" class="form-control form-control-sm"></div>
                <div class="col-md-2"><input type="number" id="mKm" class="form-control form-control-sm" placeholder="Due Km"></div>
                <div class="col-md-1"><input type="number" id="mCost" class="form-control form-control-sm" placeholder="Cost" value="8000"></div>
                <div class="col-md-2"><button class="btn btn-warning btn-sm w-100 fw-semibold" onclick="scheduleMaint()">Schedule</button></div>
            </div>
        </div>
        <div class="card kpi-card p-3">
            <h6 class="fw-bold mb-3">Maintenance History &amp; Active Service Queue</h6>
            <table class="table table-sm align-middle small">
                <thead><tr><th>Vehicle</th><th>Service</th><th>Due Date</th><th>Due Km</th><th>Cost</th><th>Status</th><th>Action</th></tr></thead>
                <tbody>
                    ${records.map(m => `<tr>
                        <td class="fw-bold">${m.vehicle.plateNo} (${m.vehicle.make} ${m.vehicle.model})</td>
                        <td>${m.serviceType}</td>
                        <td>${m.dueDate || '-'}</td>
                        <td>${m.dueMileageKm || '-'} km</td>
                        <td>PKR ${Number(m.cost).toLocaleString()}</td>
                        <td><span class="badge-status status-${m.status}">${m.status}</span></td>
                        <td>${m.status !== 'COMPLETED' ? `<button class="btn btn-success btn-sm" onclick="completeMaint(${m.id})">Mark Done</button>` : 'Done'}</td>
                    </tr>`).join('')}
                </tbody>
            </table>
        </div>
    `;
}

async function scheduleMaint() {
    try {
        await api('/api/maintenance', 'POST', {
            vehicleId: document.getElementById('mVeh').value,
            serviceType: document.getElementById('mType').value,
            dueDate: document.getElementById('mDate').value,
            dueMileageKm: document.getElementById('mKm').value,
            cost: document.getElementById('mCost').value,
            putInMaintenanceNow: true
        });
        showToast('Maintenance scheduled! Vehicle marked UNDER_MAINTENANCE and blocked from bookings.');
        switchView('maintenance');
    } catch (err) { showToast(err.message, 'danger'); }
}

async function completeMaint(id) {
    await api(`/api/maintenance/${id}/complete`, 'PATCH');
    showToast('Maintenance completed! Vehicle is now AVAILABLE.');
    switchView('maintenance');
}

// ==================== 6. TRIPS (Driver & Staff) ====================
async function renderTrips(c) {
    const trips = await api('/api/trips');
    c.innerHTML = `
        <div class="card kpi-card p-3">
            <h6 class="fw-bold mb-3">Driver Trips</h6>
            <table class="table table-sm align-middle small">
                <thead><tr><th>Trip #</th><th>Booking</th><th>Vehicle</th><th>Customer</th><th>Dates</th><th>Driver</th><th>Status</th><th>Update Status</th></tr></thead>
                <tbody>
                    ${trips.map(t => `<tr>
                        <td>#${t.id}</td>
                        <td>Booking #${t.booking.id}</td>
                        <td>${t.booking.vehicle.make} ${t.booking.vehicle.model} (${t.booking.vehicle.plateNo})</td>
                        <td>${t.booking.customer.name} (${t.booking.customer.phone})</td>
                        <td>${t.booking.startDate} &rarr; ${t.booking.endDate}</td>
                        <td>${t.driver ? t.driver.name : 'Unassigned'}</td>
                        <td><span class="badge-status status-${t.status}">${t.status}</span></td>
                        <td class="d-flex gap-1">
                            ${t.status === 'ASSIGNED' ? `<button class="btn btn-primary btn-sm" onclick="updateTrip(${t.id}, 'ON_TRIP')">Start Trip</button>
                                <button class="btn btn-outline-danger btn-sm" onclick="updateTrip(${t.id}, 'NOT_ASSIGNED')">Decline</button>` : ''}
                            ${t.status === 'ON_TRIP' ? `<button class="btn btn-success btn-sm" onclick="updateTrip(${t.id}, 'COMPLETED')">Complete Trip</button>` : ''}
                        </td>
                    </tr>`).join('') || '<tr><td colspan="8" class="text-center text-muted">No trips assigned.</td></tr>'}
                </tbody>
            </table>
        </div>
    `;
}

async function updateTrip(id, status) {
    const notes = prompt('Trip note (optional):', '') || '';
    await api(`/api/trips/${id}/status`, 'PATCH', { status, notes });
    showToast('Trip status updated to ' + status);
    switchView('trips');
}

// ==================== 11. FEEDBACK & COMPLAINTS ====================
async function renderFeedback(c) {
    const list = await api('/api/feedback');
    const isCustomer = currentUser.role === 'CUSTOMER';
    c.innerHTML = `
        ${isCustomer ? `
        <div class="card kpi-card p-3 mb-4">
            <h6 class="fw-bold mb-3">Submit a Rental Rating or Complaint</h6>
            <div class="row g-2">
                <div class="col-md-2"><select id="fbType" class="form-select form-select-sm"><option value="RATING">RATING</option><option value="COMPLAINT">COMPLAINT</option></select></div>
                <div class="col-md-2"><select id="fbRating" class="form-select form-select-sm"><option value="5">5 Stars</option><option value="4">4 Stars</option><option value="3">3 Stars</option><option value="2">2 Stars</option><option value="1">1 Star</option></select></div>
                <div class="col-md-3"><input id="fbSub" class="form-control form-control-sm" placeholder="Subject"></div>
                <div class="col-md-3"><input id="fbMsg" class="form-control form-control-sm" placeholder="Details..."></div>
                <div class="col-md-2"><button class="btn btn-warning btn-sm w-100 fw-semibold" onclick="submitFeedback()">Submit</button></div>
            </div>
        </div>` : ''}
        <div class="card kpi-card p-3">
            <table class="table table-sm align-middle small">
                <thead><tr><th>Customer</th><th>Type</th><th>Rating</th><th>Subject &amp; Message</th><th>Status</th><th>Resolution</th></tr></thead>
                <tbody>
                    ${list.map(f => `<tr>
                        <td>${f.customer.name}</td>
                        <td><span class="badge bg-dark">${f.type}</span></td>
                        <td>${f.rating ? '★'.repeat(f.rating) : '-'}</td>
                        <td><strong>${f.subject}</strong><br>${f.message}</td>
                        <td><span class="badge-status status-${f.status}">${f.status}</span></td>
                        <td>${f.status === 'OPEN' && !isCustomer ? `<button class="btn btn-success btn-sm" onclick="resolveFeedback(${f.id})">Resolve</button>` : (f.resolutionNotes || '-')}</td>
                    </tr>`).join('')}
                </tbody>
            </table>
        </div>
    `;
}

async function submitFeedback() {
    await api('/api/feedback', 'POST', {
        type: document.getElementById('fbType').value,
        rating: document.getElementById('fbRating').value,
        subject: document.getElementById('fbSub').value,
        message: document.getElementById('fbMsg').value
    });
    showToast('Submitted successfully!');
    switchView('feedback');
}

async function resolveFeedback(id) {
    const notes = prompt('Enter resolution notes:', 'Issue addressed and resolved.');
    if (!notes) return;
    await api(`/api/feedback/${id}/resolve`, 'PATCH', { resolutionNotes: notes });
    showToast('Complaint resolved.');
    switchView('feedback');
}

// ==================== 10. NOTIFICATIONS ====================
async function renderNotifications(c) {
    const items = await api('/api/notifications');
    c.innerHTML = `
        <div class="card kpi-card p-3">
            <h6 class="fw-bold mb-3">In-App Notifications</h6>
            <div class="list-group">
                ${items.map(n => `
                    <div class="list-group-item d-flex justify-content-between align-items-center ${n.readFlag ? '' : 'list-group-item-warning'}">
                        <div>
                            <span class="badge bg-dark me-2">${n.type}</span>
                            <span>${n.message}</span>
                        </div>
                        ${!n.readFlag ? `<button class="btn btn-sm btn-outline-dark" onclick="markNotifRead(${n.id})">Mark Read</button>` : '<small class="text-muted">Read</small>'}
                    </div>
                `).join('') || '<div class="text-muted text-center py-3">No notifications.</div>'}
            </div>
        </div>
    `;
}

async function markNotifRead(id) {
    await api(`/api/notifications/${id}/read`, 'PATCH');
    switchView('notifications');
}

// ==================== 2. ADMIN VIEWS ====================
async function renderAdminBranches(c) {
    branchesCache = await api('/api/branches');
    c.innerHTML = `
        <div class="card kpi-card p-3 mb-4">
            <h6 class="fw-bold mb-3">Add New Branch</h6>
            <div class="row g-2">
                <div class="col-md-3"><input id="abName" class="form-control form-control-sm" placeholder="Branch Name"></div>
                <div class="col-md-2"><input id="abCity" class="form-control form-control-sm" placeholder="City"></div>
                <div class="col-md-3"><input id="abAddr" class="form-control form-control-sm" placeholder="Address"></div>
                <div class="col-md-2"><input id="abPhone" class="form-control form-control-sm" placeholder="Phone"></div>
                <div class="col-md-2"><button class="btn btn-dark btn-sm w-100" onclick="addBranch()">+ Add Branch</button></div>
            </div>
        </div>
        <div class="card kpi-card p-3">
            <table class="table table-sm small align-middle">
                <thead><tr><th>ID</th><th>Name</th><th>City</th><th>Address</th><th>Phone</th></tr></thead>
                <tbody>${branchesCache.map(b => `<tr><td>${b.id}</td><td class="fw-bold">${b.name}</td><td>${b.city}</td><td>${b.address}</td><td>${b.phone}</td></tr>`).join('')}</tbody>
            </table>
        </div>
    `;
}

async function addBranch() {
    await api('/api/admin/branches', 'POST', {
        name: document.getElementById('abName').value,
        city: document.getElementById('abCity').value,
        address: document.getElementById('abAddr').value,
        phone: document.getElementById('abPhone').value
    });
    showToast('Branch added.');
    switchView('adminBranches');
}

async function renderAdminUsers(c) {
    const users = await api('/api/admin/users');
    c.innerHTML = `
        <div class="card kpi-card p-3 mb-4">
            <h6 class="fw-bold mb-3">Create Staff / Driver / Manager / Admin Account</h6>
            <div class="row g-2">
                <div class="col-md-2"><input id="auName" class="form-control form-control-sm" placeholder="Full Name"></div>
                <div class="col-md-2"><input id="auEmail" class="form-control form-control-sm" placeholder="Email"></div>
                <div class="col-md-2"><input id="auPhone" class="form-control form-control-sm" placeholder="Phone"></div>
                <div class="col-md-2"><select id="auRole" class="form-select form-select-sm"><option>BRANCH_STAFF</option><option>DRIVER</option><option>FLEET_MANAGER</option><option>ADMIN</option><option>CUSTOMER</option></select></div>
                <div class="col-md-2"><select id="auBranch" class="form-select form-select-sm">${branchesCache.map(b => `<option value="${b.id}">${b.city}</option>`).join('')}</select></div>
                <div class="col-md-2"><button class="btn btn-dark btn-sm w-100" onclick="createUser()">Create User</button></div>
            </div>
        </div>
        <div class="card kpi-card p-3">
            <table class="table table-sm small align-middle">
                <thead><tr><th>ID</th><th>Name</th><th>Email</th><th>Phone</th><th>Role</th><th>Status</th><th>Action</th></tr></thead>
                <tbody>${users.map(u => `<tr>
                    <td>${u.id}</td><td class="fw-bold">${u.name}</td><td>${u.email}</td><td>${u.phone}</td>
                    <td><span class="badge bg-dark">${u.role}</span></td>
                    <td>${u.active ? '<span class="badge bg-success">Active</span>' : '<span class="badge bg-danger">Disabled</span>'}</td>
                    <td><button class="btn btn-outline-secondary btn-sm" onclick="toggleUser(${u.id})">${u.active ? 'Disable' : 'Enable'}</button></td>
                </tr>`).join('')}</tbody>
            </table>
        </div>
    `;
}

async function createUser() {
    try {
        await api('/api/admin/users', 'POST', {
            name: document.getElementById('auName').value,
            email: document.getElementById('auEmail').value,
            phone: document.getElementById('auPhone').value,
            role: document.getElementById('auRole').value,
            branchId: document.getElementById('auBranch').value,
            password: 'pass123'
        });
        showToast('User created with default password: pass123');
        switchView('adminUsers');
    } catch (err) { showToast(err.message, 'danger'); }
}

async function toggleUser(id) {
    await api(`/api/admin/users/${id}/toggle-active`, 'PATCH');
    switchView('adminUsers');
}

async function renderAdminRates(c) {
    categoriesCache = await api('/api/categories');
    c.innerHTML = `
        <div class="card kpi-card p-3">
            <h6 class="fw-bold mb-3">Vehicle Categories &amp; Rental Rates (PKR)</h6>
            <table class="table table-sm small align-middle">
                <thead><tr><th>Category</th><th>Base Rate/Day</th><th>Extra Category Fee</th><th>Security Deposit</th><th>Late Fine/Hr</th><th>Driver/Day</th><th>One-Way Fee</th><th>Action</th></tr></thead>
                <tbody>${categoriesCache.map(cat => `<tr>
                    <td class="fw-bold">${cat.categoryName}</td>
                    <td><input type="number" id="r-base-${cat.id}" class="form-control form-control-sm" value="${cat.baseDailyRate}"></td>
                    <td><input type="number" id="r-extra-${cat.id}" class="form-control form-control-sm" value="${cat.extraCategoryFee}"></td>
                    <td><input type="number" id="r-dep-${cat.id}" class="form-control form-control-sm" value="${cat.securityDeposit}"></td>
                    <td><input type="number" id="r-late-${cat.id}" class="form-control form-control-sm" value="${cat.lateFinePerHour}"></td>
                    <td><input type="number" id="r-drv-${cat.id}" class="form-control form-control-sm" value="${cat.driverDailyCharge}"></td>
                    <td><input type="number" id="r-ow-${cat.id}" class="form-control form-control-sm" value="${cat.oneWayDropoffFee}"></td>
                    <td><button class="btn btn-warning btn-sm fw-semibold" onclick="saveCategoryRate(${cat.id}, '${cat.categoryName}')">Save</button></td>
                </tr>`).join('')}</tbody>
            </table>
        </div>
    `;
}

async function saveCategoryRate(id, name) {
    await api(`/api/admin/categories/${id}`, 'PUT', {
        categoryName: name,
        baseDailyRate: Number(document.getElementById('r-base-' + id).value),
        extraCategoryFee: Number(document.getElementById('r-extra-' + id).value),
        securityDeposit: Number(document.getElementById('r-dep-' + id).value),
        lateFinePerHour: Number(document.getElementById('r-late-' + id).value),
        driverDailyCharge: Number(document.getElementById('r-drv-' + id).value),
        oneWayDropoffFee: Number(document.getElementById('r-ow-' + id).value),
        description: name + ' category'
    });
    showToast(`${name} rates updated!`);
}

// Start App
initSession();
