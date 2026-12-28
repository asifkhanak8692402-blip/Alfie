const chat = document.getElementById("chat");
const input = document.getElementById("message");
const sendBtn = document.getElementById("sendBtn");
const micBtn = document.getElementById("micBtn");
const settings = document.getElementById("settings");
const accessCodeInput = document.getElementById("accessCode");
let conversationId = localStorage.getItem("alfie_conversation_id") || "";
let busy = false;
accessCodeInput.value = localStorage.getItem("alfie_access_code") || "";

function addMessage(text, who, extra = "") {
  document.getElementById("welcome")?.remove();
  const el = document.createElement("div");
  el.className = "message " + who + (extra ? " " + extra : "");
  el.textContent = text;
  chat.appendChild(el);
  chat.scrollTop = chat.scrollHeight;
  return el;
}

async function sendMessage(text) {
  if (busy || !text.trim()) return;
  busy = true;
  sendBtn.disabled = true;
  addMessage(text.trim(), "user");
  input.value = "";
  input.style.height = "42px";
  const typing = document.createElement("div");
  typing.className = "typing";
  typing.textContent = "ALFIE is thinking…";
  chat.appendChild(typing);
  chat.scrollTop = chat.scrollHeight;
  try {
    const response = await fetch("/api/chat", {
      method: "POST",
      headers: { "Content-Type": "application/json", "x-alfie-access-code": localStorage.getItem("alfie_access_code") || "" },
      body: JSON.stringify({ message: text.trim(), conversationId })
    });
    const data = await response.json();
    typing.remove();
    if (!response.ok) throw new Error(data.error || "Request failed");
    conversationId = data.conversationId || conversationId;
    if (conversationId) localStorage.setItem("alfie_conversation_id", conversationId);
    const reply = addMessage(data.reply || "I don't have a reply yet.", "alfie");
    speak(data.reply || "");
  } catch (error) {
    typing.remove();
    addMessage(error.message || "Something went wrong. Please try again.", "alfie", "error");
  } finally {
    busy = false;
    sendBtn.disabled = false;
    input.focus();
  }
}

function speak(text) {
  if (!("speechSynthesis" in window) || !text) return;
  window.speechSynthesis.cancel();
  const utterance = new SpeechSynthesisUtterance(text);
  utterance.lang = "en-IN";
  utterance.rate = 1;
  window.speechSynthesis.speak(utterance);
}

sendBtn.addEventListener("click", () => sendMessage(input.value));
input.addEventListener("keydown", event => {
  if (event.key === "Enter" && !event.shiftKey) {
    event.preventDefault();
    sendMessage(input.value);
  }
});
input.addEventListener("input", () => {
  input.style.height = "42px";
  input.style.height = Math.min(input.scrollHeight, 130) + "px";
});
document.querySelectorAll(".suggestion").forEach(button => button.addEventListener("click", () => sendMessage(button.textContent)));

document.getElementById("settingsBtn").addEventListener("click", () => settings.showModal());
document.getElementById("saveSettings").addEventListener("click", () => {
  localStorage.setItem("alfie_access_code", accessCodeInput.value.trim());
});
document.getElementById("clearChat").addEventListener("click", () => {
  chat.innerHTML = "";
  localStorage.removeItem("alfie_conversation_id");
  conversationId = "";
  settings.close();
  location.reload();
});

const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
if (SpeechRecognition) {
  const recognition = new SpeechRecognition();
  recognition.lang = "en-IN";
  recognition.interimResults = false;
  micBtn.addEventListener("click", () => {
    try { recognition.start(); micBtn.textContent = "🔴"; } catch (_) {}
  });
  recognition.onresult = event => {
    input.value = event.results[0][0].transcript;
    input.dispatchEvent(new Event("input"));
  };
  recognition.onend = () => { micBtn.textContent = "🎙"; };
  recognition.onerror = () => { micBtn.textContent = "🎙"; };
} else {
  micBtn.title = "Voice input is not supported by this browser";
  micBtn.addEventListener("click", () => addMessage("Voice input is not supported in this browser. Try Chrome on Android.", "alfie"));
}
