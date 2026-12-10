'use strict';

const state = { flights: [], passengers: [], reservations: [] };

const TRIP_TYPES = { ONE_WAY: 'W jedną stronę', ROUND_TRIP: 'Lot + powrót' };

// ---------- API ----------

class ApiError extends Error {
    constructor(problem) {
        super(problem.detail || 'Wystąpił nieoczekiwany błąd');
        this.fieldErrors = problem.errors || [];
    }
}

async function api(method, url, body) {
    const options = { method, headers: {} };
    if (body !== undefined) {
        options.headers['Content-Type'] = 'application/json';
        options.body = JSON.stringify(body);
    }
    let response;
    try {
        response = await fetch(url, options);
    } catch (e) {
        throw new ApiError({ detail: 'Brak połączenia z serwerem' });
    }
    if (response.status === 204) {
        return null;
    }
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
        throw new ApiError(data);
    }
    return data;
}

// ---------- DOM helpers ----------

/** Tworzy element; dzieci tekstowe trafiają do textContent, więc dane z API nie są interpretowane jako HTML. */
function el(tag, attrs = {}, ...children) {
    const node = document.createElement(tag);
    for (const [key, value] of Object.entries(attrs)) {
        if (key === 'class') node.className = value;
        else if (key.startsWith('on')) node.addEventListener(key.slice(2), value);
        else node.setAttribute(key, value);
    }
    for (const child of children.flat()) {
        if (child === null || child === undefined || child === false) continue;
        node.append(child instanceof Node ? child : document.createTextNode(String(child)));
    }
    return node;
}

function formatDateTime(iso) {
    return new Date(iso).toLocaleString('pl-PL', { dateStyle: 'medium', timeStyle: 'short' });
}

function formatDuration(minutes) {
    const h = Math.floor(minutes / 60);
    const m = minutes % 60;
    return h ? `${h} h ${m} min` : `${m} min`;
}

function statusBadge(departed) {
    return departed
        ? el('span', { class: 'badge badge--past' }, 'Odbył się')
        : el('span', { class: 'badge badge--ok' }, 'Zaplanowany');
}

function rowActions(onEdit, onDelete) {
    return el('td', {}, el('div', { class: 'row-actions' },
        onEdit && el('button', { class: 'btn btn--ghost btn--small', type: 'button', onclick: onEdit }, 'Edytuj'),
        el('button', { class: 'btn btn--danger btn--small', type: 'button', onclick: onDelete }, 'Usuń')));
}

function emptyRow(colspan, text) {
    return el('tr', {}, el('td', { class: 'empty', colspan }, text));
}

let toastTimer;
function toast(message, isError = false) {
    const node = document.getElementById('toast');
    node.textContent = message;
    node.classList.toggle('is-error', isError);
    node.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { node.hidden = true; }, isError ? 6000 : 4000);
}

// ---------- Formularze ----------

function setEditing(form, editing) {
    const title = form.querySelector('h2');
    title.textContent = editing ? title.dataset.titleEdit : title.dataset.titleCreate;
    form.querySelector('.js-cancel').hidden = !editing;
    form.classList.toggle('is-editing', editing);
}

function resetForm(form) {
    form.reset();
    form.elements.id.value = '';
    clearErrors(form);
    setEditing(form, false);
}

function clearErrors(form) {
    const list = form.querySelector('.errors');
    list.replaceChildren();
    list.hidden = true;
    form.querySelectorAll('.invalid').forEach(input => input.classList.remove('invalid'));
}

function showErrors(form, error) {
    clearErrors(form);
    const list = form.querySelector('.errors');
    const messages = error.fieldErrors.length ? error.fieldErrors.map(e => e.message) : [error.message];
    list.append(...messages.map(message => el('li', {}, message)));
    list.hidden = false;
    for (const { field } of error.fieldErrors) {
        form.elements[field]?.classList.add('invalid');
    }
}

function intOrNull(value) {
    return value === '' ? null : Number(value);
}

async function submitForm(form, url, payload, successMessage) {
    const id = form.elements.id.value;
    try {
        const saved = await api(id ? 'PUT' : 'POST', id ? `${url}/${id}` : url, payload);
        resetForm(form);
        toast(successMessage(saved, Boolean(id)));
        await refreshAll();
        return true;
    } catch (error) {
        showErrors(form, error);
        return false;
    }
}

async function confirmAndDelete(url, question, successMessage) {
    if (!confirm(question)) return;
    try {
        await api('DELETE', url);
        toast(successMessage);
        await refreshAll();
    } catch (error) {
        toast(error.message, true);
    }
}

// ---------- Loty ----------

const flightForm = document.getElementById('flight-form');

function renderFlights() {
    const rows = state.flights.map(flight => el('tr', {},
        el('td', { class: 'mono' }, flight.flightNumber),
        el('td', {}, `${flight.departureAirport} → ${flight.arrivalAirport}`),
        el('td', {}, formatDateTime(flight.departureTime)),
        el('td', {}, formatDuration(flight.durationMinutes)),
        el('td', {}, TRIP_TYPES[flight.tripType]),
        el('td', {}, `${flight.availableSeatCount} / ${flight.seatCount}`,
            flight.reservedSeats.length
                ? el('span', { class: 'sub' }, `zajęte: ${flight.reservedSeats.join(', ')}`)
                : null),
        el('td', {}, statusBadge(flight.departed)),
        rowActions(() => editFlight(flight), () => confirmAndDelete(`/api/flights/${flight.id}`,
            `Usunąć lot ${flight.flightNumber}? Zostaną też usunięte wszystkie rezerwacje na ten lot (${flight.reservedSeats.length}).`,
            `Usunięto lot ${flight.flightNumber}`))));
    document.getElementById('flights-table').replaceChildren(...(rows.length ? rows : [emptyRow(8, 'Brak lotów')]));
}

function editFlight(flight) {
    const f = flightForm.elements;
    f.id.value = flight.id;
    f.flightNumber.value = flight.flightNumber;
    f.departureAirport.value = flight.departureAirport;
    f.arrivalAirport.value = flight.arrivalAirport;
    f.departureTime.value = flight.departureTime.slice(0, 16);
    f.durationMinutes.value = flight.durationMinutes;
    f.seatCount.value = flight.seatCount;
    f.tripType.value = flight.tripType;
    clearErrors(flightForm);
    setEditing(flightForm, true);
    flightForm.scrollIntoView({ behavior: 'smooth' });
}

flightForm.addEventListener('submit', event => {
    event.preventDefault();
    const f = flightForm.elements;
    submitForm(flightForm, '/api/flights', {
        flightNumber: f.flightNumber.value.trim().toUpperCase(),
        departureAirport: f.departureAirport.value,
        arrivalAirport: f.arrivalAirport.value,
        departureTime: f.departureTime.value || null,
        durationMinutes: intOrNull(f.durationMinutes.value),
        seatCount: intOrNull(f.seatCount.value),
        tripType: f.tripType.value,
    }, (flight, updated) => `${updated ? 'Zaktualizowano' : 'Dodano'} lot ${flight.flightNumber}`);
});

// ---------- Pasażerowie ----------

const passengerForm = document.getElementById('passenger-form');

function renderPassengers() {
    const rows = state.passengers.map(passenger => el('tr', {},
        el('td', {}, `${passenger.firstName} ${passenger.lastName}`),
        el('td', {}, passenger.email),
        el('td', {}, passenger.phoneNumber),
        rowActions(() => editPassenger(passenger), () => confirmAndDelete(`/api/passengers/${passenger.id}`,
            `Usunąć pasażera ${passenger.firstName} ${passenger.lastName}? Zostaną też usunięte jego rezerwacje.`,
            'Usunięto pasażera'))));
    document.getElementById('passengers-table').replaceChildren(...(rows.length ? rows : [emptyRow(4, 'Brak pasażerów')]));
}

function editPassenger(passenger) {
    const f = passengerForm.elements;
    f.id.value = passenger.id;
    f.firstName.value = passenger.firstName;
    f.lastName.value = passenger.lastName;
    f.email.value = passenger.email;
    f.phoneNumber.value = passenger.phoneNumber;
    clearErrors(passengerForm);
    setEditing(passengerForm, true);
    passengerForm.scrollIntoView({ behavior: 'smooth' });
}

passengerForm.addEventListener('submit', event => {
    event.preventDefault();
    const f = passengerForm.elements;
    submitForm(passengerForm, '/api/passengers', {
        firstName: f.firstName.value,
        lastName: f.lastName.value,
        email: f.email.value,
        phoneNumber: f.phoneNumber.value,
    }, (passenger, updated) => `${updated ? 'Zaktualizowano' : 'Dodano'} pasażera ${passenger.firstName} ${passenger.lastName}`);
});

// ---------- Rezerwacje ----------

const reservationForm = document.getElementById('reservation-form');
/** Rezerwacja w trakcie edycji - jej obecne miejsce musi być dostępne na liście, mimo że jest "zajęte". */
let editedReservation = null;

function renderReservations() {
    const rows = state.reservations.map(r => el('tr', {},
        el('td', { class: 'mono' }, r.reservationNumber),
        el('td', {}, el('span', { class: 'mono' }, r.flightNumber),
            el('span', { class: 'sub' }, `${r.departureAirport} → ${r.arrivalAirport}`)),
        el('td', {}, formatDateTime(r.departureTime)),
        el('td', {}, r.seatNumber),
        el('td', {}, r.passengerFullName),
        el('td', {}, r.passengerEmail, el('span', { class: 'sub' }, r.passengerPhoneNumber)),
        el('td', {}, statusBadge(r.departed)),
        rowActions(r.departed ? null : () => editReservation(r), () => confirmAndDelete(`/api/reservations/${r.id}`,
            `Anulować rezerwację ${r.reservationNumber}?`, `Anulowano rezerwację ${r.reservationNumber}`))));
    document.getElementById('reservations-table').replaceChildren(...(rows.length ? rows : [emptyRow(8, 'Brak rezerwacji')]));
}

function fillReservationSelects() {
    const f = reservationForm.elements;
    const selectedFlight = f.flightId.value;
    const selectedPassenger = f.passengerId.value;

    const bookableFlights = state.flights.filter(flight => !flight.departed);
    f.flightId.replaceChildren(
        el('option', { value: '' }, bookableFlights.length ? '— wybierz lot —' : 'Brak lotów do rezerwacji'),
        ...bookableFlights.map(flight => el('option', { value: flight.id },
            `${flight.flightNumber}: ${flight.departureAirport} → ${flight.arrivalAirport}, ${formatDateTime(flight.departureTime)}`)));
    f.passengerId.replaceChildren(
        el('option', { value: '' }, state.passengers.length ? '— wybierz pasażera —' : 'Najpierw dodaj pasażera'),
        ...state.passengers.map(p => el('option', { value: p.id }, `${p.firstName} ${p.lastName} (${p.email})`)));

    f.flightId.value = selectedFlight;
    f.passengerId.value = selectedPassenger;
}

async function loadSeats(preselect) {
    const f = reservationForm.elements;
    const flightId = f.flightId.value;
    if (!flightId) {
        f.seatNumber.replaceChildren(el('option', { value: '' }, '— najpierw wybierz lot —'));
        return;
    }
    try {
        const seats = await api('GET', `/api/flights/${flightId}/available-seats`);
        if (editedReservation && String(editedReservation.flightId) === flightId) {
            seats.push(editedReservation.seatNumber);
            seats.sort((a, b) => a - b);
        }
        f.seatNumber.replaceChildren(
            el('option', { value: '' }, seats.length ? `— wybierz miejsce (wolnych: ${seats.length}) —` : 'Brak wolnych miejsc'),
            ...seats.map(seat => el('option', { value: seat }, `Miejsce ${seat}`)));
        if (preselect) f.seatNumber.value = preselect;
    } catch (error) {
        toast(error.message, true);
    }
}

function editReservation(reservation) {
    editedReservation = reservation;
    const f = reservationForm.elements;
    f.id.value = reservation.id;
    f.flightId.value = reservation.flightId;
    f.passengerId.value = reservation.passengerId;
    clearErrors(reservationForm);
    setEditing(reservationForm, true);
    loadSeats(reservation.seatNumber);
    reservationForm.scrollIntoView({ behavior: 'smooth' });
}

reservationForm.elements.flightId.addEventListener('change', () => loadSeats());

reservationForm.addEventListener('submit', async event => {
    event.preventDefault();
    const f = reservationForm.elements;
    const saved = await submitForm(reservationForm, '/api/reservations', {
        flightId: intOrNull(f.flightId.value),
        passengerId: intOrNull(f.passengerId.value),
        seatNumber: intOrNull(f.seatNumber.value),
    }, (r, updated) => updated
        ? `Zaktualizowano rezerwację ${r.reservationNumber}`
        : `Utworzono rezerwację ${r.reservationNumber} - potwierdzenie wysłano na ${r.passengerEmail}`);
    if (saved) {
        editedReservation = null;
        loadSeats();
    }
});

// ---------- Wspólne ----------

for (const form of [flightForm, passengerForm, reservationForm]) {
    form.querySelector('.js-cancel').addEventListener('click', () => {
        resetForm(form);
        if (form === reservationForm) {
            editedReservation = null;
            loadSeats();
        }
    });
}

async function refreshAll() {
    try {
        [state.flights, state.passengers, state.reservations] = await Promise.all([
            api('GET', '/api/flights'),
            api('GET', '/api/passengers'),
            api('GET', '/api/reservations'),
        ]);
    } catch (error) {
        toast(error.message, true);
        return;
    }
    renderFlights();
    renderPassengers();
    renderReservations();
    fillReservationSelects();
}

document.querySelectorAll('.tab').forEach(tab => tab.addEventListener('click', () => {
    document.querySelectorAll('.tab').forEach(t => t.classList.toggle('is-active', t === tab));
    document.querySelectorAll('.panel').forEach(panel => { panel.hidden = panel.id !== tab.dataset.tab; });
}));

refreshAll().then(() => loadSeats());
