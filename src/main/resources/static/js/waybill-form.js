(function () {
  const container = document.getElementById("nodesContainer");
  const template = document.getElementById("nodeTemplate");
  const addBtn = document.getElementById("addNodeBtn");
  const emptyHint = document.getElementById("emptyNodesHint");
  if (!container || !template || !addBtn) return;

  function updateEmptyHint() {
    if (!emptyHint) return;
    emptyHint.style.display = container.children.length === 0 ? "" : "none";
  }

  function reindexNodes() {
    const blocks = container.querySelectorAll(".node-block");
    blocks.forEach((block, index) => {
      block.querySelectorAll("[name]").forEach((input) => {
        input.name = input.name.replace(/nodes\[\d+\]/, "nodes[" + index + "]");
      });
    });
  }

  function bindRemove(btn) {
    btn.addEventListener("click", function () {
      btn.closest(".node-block").remove();
      reindexNodes();
      updateEmptyHint();
    });
  }

  container.querySelectorAll(".remove-node").forEach(bindRemove);

  addBtn.addEventListener("click", function () {
    const index = container.children.length;
    const html = template.innerHTML.replace(/IDX/g, String(index));
    const wrapper = document.createElement("div");
    wrapper.innerHTML = html.trim();
    const block = wrapper.firstElementChild;
    container.appendChild(block);
    bindRemove(block.querySelector(".remove-node"));
    updateEmptyHint();
  });

  updateEmptyHint();
})();
