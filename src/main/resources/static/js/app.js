// Small touches only: every page also works without JavaScript.
document.addEventListener("DOMContentLoaded", () => {

  // "Add a patient": only show the fields that belong to the chosen kind of animal.
  const form = document.getElementById("animal-form");
  if (form) {
    const update = () => {
      const kind = form.querySelector("input[name=kind]:checked").value;
      form.querySelectorAll("[data-for]").forEach(field => {
        const show = field.dataset.for.split(" ").includes(kind);
        field.hidden = !show;
        field.querySelectorAll("input, select").forEach(input => { input.disabled = !show; });
      });
    };
    form.querySelectorAll("input[name=kind]").forEach(radio => radio.addEventListener("change", update));
    update();
  }

  // Booking form: show the vet's day (already booked + free times) before booking.
  const booking = document.getElementById("booking-form");
  if (booking) {
    const box = document.getElementById("availability");
    const check = document.getElementById("time-check");
    const field = name => booking.querySelector(`[name=${name}]`);
    const minutesOf = hhmm => { const [h, m] = hhmm.split(":").map(Number); return h * 60 + m; };

    // Says whether the chosen time fits inside one of the free gaps.
    const checkTime = () => {
      const slots = [...box.querySelectorAll(".slot")];
      const time = field("time").value;
      slots.forEach(s => s.classList.toggle("is-chosen", s.dataset.from === time));
      if (!time || !box.querySelector(".availability")) { check.hidden = true; return; }
      const from = minutesOf(time);
      const to = from + Number(field("durationMinutes").value || 0);
      const fits = slots.some(s => from >= minutesOf(s.dataset.from) && to <= minutesOf(s.dataset.to));
      check.hidden = false;
      check.className = "time-check " + (fits ? "ok" : "warn");
      check.textContent = fits ? "This time is free." : "This time overlaps a booking or is outside opening hours.";
    };

    const load = () => {
      const params = new URLSearchParams({
        vetId: field("vetId").value,
        date: field("date").value,
        animalId: field("animalId").value,
        durationMinutes: field("durationMinutes").value || "30"
      });
      if (!params.get("vetId") || !params.get("date")) { box.innerHTML = ""; checkTime(); return; }
      fetch(`${booking.dataset.availability}?${params}`, { headers: { "Accept": "text/html" } })
        .then(response => response.ok ? response.text() : "")
        .then(html => { box.innerHTML = html; checkTime(); })
        .catch(() => { box.innerHTML = ""; });
    };

    // Clicking a free time puts it in the Time field.
    box.addEventListener("click", event => {
      const slot = event.target.closest(".slot");
      if (slot) { field("time").value = slot.dataset.from; checkTime(); }
    });
    ["vetId", "date", "animalId", "durationMinutes"].forEach(name => field(name).addEventListener("change", load));
    field("time").addEventListener("input", checkTime);
    load();
  }

  // "Give a vaccine": with a schedule chosen, name and dose come from the schedule;
  // pick the matching product from stock and suggest its price.
  document.querySelectorAll(".vaccine-form").forEach(vform => {
    const schedule = vform.querySelector("[name=vaccinationScheduleId]");
    const unscheduled = vform.querySelector("[data-unscheduled]");
    const product = vform.querySelector("[name=productId]");
    const cost = vform.querySelector("[name=cost]");
    const name = vform.querySelector("[name=vaccineName]");

    const matchProduct = vaccine => {
      if (!vaccine) return;
      const match = [...product.options].find(o => o.text.toLowerCase().includes(vaccine.toLowerCase()));
      if (match) { product.value = match.value; }
    };
    const suggestCost = () => {
      const price = product.selectedOptions[0]?.dataset.price;
      if (price && !cost.dataset.touched) { cost.value = price; }
    };
    const update = () => {
      const onSchedule = schedule.value !== "";
      unscheduled.hidden = onSchedule;
      name.required = !onSchedule;
      if (onSchedule) { matchProduct(schedule.selectedOptions[0].dataset.vaccine); }
      suggestCost();
    };
    schedule.addEventListener("change", update);
    name.addEventListener("change", () => { matchProduct(name.value); suggestCost(); });
    product.addEventListener("change", suggestCost);
    cost.addEventListener("input", () => { cost.dataset.touched = "yes"; });
    update();
  });

  // "Complete surgery": suggest a follow-up one week from now at 10:00.
  document.querySelectorAll("input[data-default=week]").forEach(input => {
    const d = new Date();
    d.setDate(d.getDate() + 7);
    const pad = n => String(n).padStart(2, "0");
    input.value = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T10:00`;
  });

  // Success messages fade away after a few seconds.
  document.querySelectorAll(".toast.ok").forEach(toast => {
    setTimeout(() => { toast.style.transition = "opacity .5s"; toast.style.opacity = "0"; }, 5000);
  });
});
