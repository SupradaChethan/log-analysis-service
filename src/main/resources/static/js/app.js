// Chat application state
const state = {
    conversationId: null,
    isLoading: false,
    services: []
};

// DOM elements
const chatMessages = document.getElementById('chatMessages');
const messageInput = document.getElementById('messageInput');
const sendButton = document.getElementById('sendButton');
const clearChatButton = document.getElementById('clearChat');
const serviceSelect = document.getElementById('serviceSelect');
const suggestionsContainer = document.getElementById('suggestionsContainer');

// Initialize
document.addEventListener('DOMContentLoaded', () => {
    setupEventListeners();
    generateUniqueConversationId();
    loadServices();
});

function setupEventListeners() {
    sendButton.addEventListener('click', sendMessage);
    clearChatButton.addEventListener('click', clearConversation);

    messageInput.addEventListener('keydown', (e) => {
        if (e.key === 'Enter' && !e.shiftKey) {
            e.preventDefault();
            sendMessage();
        }
    });

    // Auto-resize textarea
    messageInput.addEventListener('input', () => {
        messageInput.style.height = 'auto';
        messageInput.style.height = messageInput.scrollHeight + 'px';
    });

    // Service selection handler
    serviceSelect.addEventListener('change', (e) => {
        if (e.target.value) {
            const selectedService = state.services.find(s => s.id === e.target.value);
            if (selectedService) {
                // Optionally show a message about the selected service
                console.log('Selected service:', selectedService);
            }
        }
    });

    // Shortcut buttons handler
    document.querySelectorAll('.shortcut-btn').forEach(btn => {
        btn.addEventListener('click', () => {
            const prompt = btn.getAttribute('data-prompt');
            messageInput.value = prompt;
            messageInput.focus();
            messageInput.style.height = 'auto';
            messageInput.style.height = messageInput.scrollHeight + 'px';
        });
    });
}

function generateUniqueConversationId() {
    state.conversationId = 'conv_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9);
}

async function loadServices() {
    try {
        const response = await fetch('/api/chat/services');
        if (!response.ok) {
            throw new Error('Failed to load services');
        }

        const services = await response.json();
        state.services = services;

        // Populate service dropdown
        serviceSelect.innerHTML = '<option value="">-- Select a service --</option>';
        services.forEach(service => {
            const option = document.createElement('option');
            option.value = service.id;
            option.textContent = `${service.name} (${service.environment})`;
            option.title = service.description;
            serviceSelect.appendChild(option);
        });

    } catch (error) {
        console.error('Error loading services:', error);
        addMessage(
            'Warning: Could not load services. Please refresh the page.',
            'ai',
            true
        );
    }
}

async function sendMessage() {
    const message = messageInput.value.trim();

    if (!message || state.isLoading) {
        return;
    }

    const userType = 'technical'; // Default to technical user
    const serviceName = serviceSelect.value;

    // Display user message
    addMessage(message, 'user');
    messageInput.value = '';
    messageInput.style.height = 'auto';

    // Show typing indicator
    const typingIndicator = showTypingIndicator();

    // Disable input while processing
    setLoading(true);

    try {
        const response = await fetch('/api/chat/message', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                message: message,
                conversationId: state.conversationId,
                userType: userType,
                serviceName: serviceName || null
            })
        });

        if (!response.ok) {
            throw new Error('Failed to get response from server');
        }

        const data = await response.json();

        // Update conversation ID if it's a new conversation
        if (data.conversationId) {
            state.conversationId = data.conversationId;
        }

        // Remove typing indicator
        removeTypingIndicator(typingIndicator);

        // Display AI response
        addMessage(data.response, 'ai');

        // Display suggestions
        displaySuggestions(data.suggestions);

    } catch (error) {
        console.error('Error:', error);
        removeTypingIndicator(typingIndicator);
        addMessage(
            'I apologize, but I encountered an error processing your request. Please make sure the server is running and try again.',
            'ai',
            true
        );
    } finally {
        setLoading(false);
    }
}

function addMessage(text, sender, isError = false) {
    const messageDiv = document.createElement('div');
    messageDiv.className = `message ${sender}`;

    const label = document.createElement('div');
    label.className = 'message-label';
    label.textContent = sender === 'user' ? 'You' : 'AI Assistant';
    if (isError) {
        label.innerHTML += '<span style="color: var(--error); margin-left: 8px;">⚠</span>';
    }

    const content = document.createElement('div');
    content.className = 'message-content';
    content.textContent = text;

    messageDiv.appendChild(label);
    messageDiv.appendChild(content);

    chatMessages.appendChild(messageDiv);
    scrollToBottom();
}

function showTypingIndicator() {
    const typingDiv = document.createElement('div');
    typingDiv.className = 'typing-indicator';
    typingDiv.id = 'typingIndicator';

    for (let i = 0; i < 3; i++) {
        const dot = document.createElement('span');
        typingDiv.appendChild(dot);
    }

    chatMessages.appendChild(typingDiv);
    scrollToBottom();

    return typingDiv;
}

function removeTypingIndicator(indicator) {
    if (indicator && indicator.parentNode) {
        indicator.parentNode.removeChild(indicator);
    }
}

function displaySuggestions(suggestions) {
    suggestionsContainer.innerHTML = '';

    if (!suggestions || suggestions.length === 0) {
        return;
    }

    suggestions.forEach(suggestion => {
        const chip = document.createElement('div');
        chip.className = 'suggestion-chip';
        chip.textContent = suggestion;
        chip.addEventListener('click', () => {
            messageInput.value = suggestion;
            messageInput.focus();
            // Auto resize
            messageInput.style.height = 'auto';
            messageInput.style.height = messageInput.scrollHeight + 'px';
        });
        suggestionsContainer.appendChild(chip);
    });
}

function clearConversation() {
    if (confirm('Are you sure you want to start a new conversation? This will clear all chat history.')) {
        // Clear UI
        chatMessages.innerHTML = '';
        suggestionsContainer.innerHTML = '';

        // Clear server-side conversation
        if (state.conversationId) {
            fetch(`/api/chat/clear/${state.conversationId}`, {
                method: 'POST'
            }).catch(err => console.error('Error clearing conversation:', err));
        }

        // Generate new conversation ID
        generateUniqueConversationId();
    }
}

function setLoading(loading) {
    state.isLoading = loading;
    sendButton.disabled = loading;
    messageInput.disabled = loading;
    serviceSelect.disabled = loading;

    if (loading) {
        sendButton.innerHTML = '<div class="loading"></div>';
    } else {
        sendButton.innerHTML = `
            <svg width="20" height="20" viewBox="0 0 20 20" fill="currentColor">
                <path d="M10.894 2.553a1 1 0 00-1.788 0l-7 14a1 1 0 001.169 1.409l5-1.429A1 1 0 009 15.571V11a1 1 0 112 0v4.571a1 1 0 00.725.962l5 1.428a1 1 0 001.17-1.408l-7-14z"/>
            </svg>
        `;
    }
}

function scrollToBottom() {
    chatMessages.scrollTop = chatMessages.scrollHeight;
}
