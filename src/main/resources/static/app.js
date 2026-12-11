const welcome = document.querySelector("#welcome");
const gamePanel = document.querySelector("#game");
const errorPanel = document.querySelector("#error");
const messagePanel = document.querySelector("#message");
const answersPanel = document.querySelector("#answers");
let gameId;

async function request(path, body) {
  const response = await fetch(path, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body)
  });
  const payload = await response.json();
  if (!response.ok) throw new Error(payload.message || "The request could not be completed.");
  return payload;
}

function showError(message) {
  errorPanel.textContent = message;
}

function render(state) {
  welcome.hidden = true;
  gamePanel.hidden = false;
  errorPanel.textContent = "";
  document.querySelector("#question-count").textContent =
    state.finished ? "Game complete" : `Question ${state.questionNumber} of ${state.totalQuestions}`;
  document.querySelector("#prize").textContent = `Prize secured: ₦${state.earned.toLocaleString()}`;
  document.querySelector("#question").textContent = state.question || "";
  messagePanel.textContent = state.message || "";
  answersPanel.replaceChildren();

  if (!state.finished) {
    for (const [letter, text] of Object.entries(state.options)) {
      const button = document.createElement("button");
      button.className = "answer";
      button.textContent = `${letter}. ${text}`;
      button.addEventListener("click", () => submitAnswer(letter));
      answersPanel.append(button);
    }
  }
  document.querySelector("#restart-button").hidden = !state.finished;
}

async function startGame() {
  try {
    const state = await request("/api/games", {
      name: document.querySelector("#player-name").value
    });
    gameId = state.gameId;
    render(state);
  } catch (error) {
    showError(error.message);
  }
}

async function submitAnswer(answer) {
  for (const button of answersPanel.querySelectorAll("button")) button.disabled = true;
  try {
    render(await request(`/api/games/${gameId}/answer`, { answer }));
  } catch (error) {
    showError(error.message);
    for (const button of answersPanel.querySelectorAll("button")) button.disabled = false;
  }
}

document.querySelector("#start-button").addEventListener("click", startGame);
document.querySelector("#player-name").addEventListener("keydown", event => {
  if (event.key === "Enter") startGame();
});
document.querySelector("#restart-button").addEventListener("click", () => {
  gamePanel.hidden = true;
  welcome.hidden = false;
  document.querySelector("#player-name").focus();
});
