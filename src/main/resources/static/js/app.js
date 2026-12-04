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

  // Booking form: suggest tomorrow at 09:00.
  const start = document.querySelector("input[name=start]");
  if (start && !start.value) {
    const d = new Date();
    d.setDate(d.getDate() + 1);
    const pad = n => String(n).padStart(2, "0");
    start.value = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T09:00`;
  }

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
