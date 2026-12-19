import React, { useState, useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../api';
import MessageBubble from '../components/MessageBubble';
import ImageUpload from '../components/ImageUpload';
import styles from './ChatPage.module.css';

const ChatPage = () => {
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [imageBase64, setImageBase64] = useState(null);
  const [isThinking, setIsThinking] = useState(false);
  const [activeJobId, setActiveJobId] = useState(null);
  
  const textareaRef = useRef(null);
  const messagesEndRef = useRef(null);
  const navigate = useNavigate();
  const pollIntervalRef = useRef(null);

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  };

  useEffect(() => {
    loadHistory();
  }, []);

  useEffect(() => {
    scrollToBottom();
  }, [messages, isThinking]);

  useEffect(() => {
    if (activeJobId) {
      pollIntervalRef.current = setInterval(pollJobStatus, 1000);
    }
    return () => {
      if (pollIntervalRef.current) clearInterval(pollIntervalRef.current);
    };
  }, [activeJobId]);

  const loadHistory = async () => {
    try {
      const response = await api.get('/api/chat/history');
      if (response.data && response.data.length > 0) {
        setMessages(response.data);
      } else {
        // Show initial welcome message if no history
        setMessages([{
          role: 'assistant',
          content: 'Namaste! I am Shobhit GPT, the official AI assistant of Shobhit University. How can I help you today?'
        }]);
      }
    } catch (err) {
      console.error("Failed to load history", err);
    }
  };

  const handleLogout = () => {
    localStorage.removeItem('token');
    navigate('/login');
  };

  const pollJobStatus = async () => {
    if (!activeJobId) return;
    try {
      const response = await api.get(`/api/chat/status/${activeJobId}`);
      if (response.data.status === 'DONE') {
        clearInterval(pollIntervalRef.current);
        setActiveJobId(null);
        setIsThinking(false);
        setMessages(prev => [...prev, { role: 'assistant', content: response.data.response }]);
      } else if (response.data.status === 'ERROR') {
        clearInterval(pollIntervalRef.current);
        setActiveJobId(null);
        setIsThinking(false);
        setMessages(prev => [...prev, { role: 'system', content: `Error: ${response.data.error}` }]);
      }
    } catch (err) {
      console.error("Polling error", err);
      clearInterval(pollIntervalRef.current);
      setActiveJobId(null);
      setIsThinking(false);
      setMessages(prev => [...prev, { role: 'system', content: `Error: Polling failed.` }]);
    }
  };

  const handleSend = async (e) => {
    e.preventDefault();
    if (!input.trim() && !imageBase64) return;
    if (isThinking) return;

    const userMessage = input.trim();
    const currentImage = imageBase64;
    
    setInput('');
    setImageBase64(null);
    setIsThinking(true);

    setMessages(prev => [...prev, { role: 'user', content: userMessage, imageBase64: currentImage }]);

    try {
      const response = await api.post('/api/chat', { 
        message: userMessage,
        imageBase64: currentImage 
      });
      if (response.data && response.data.jobId) {
        setActiveJobId(response.data.jobId);
      }
    } catch (err) {
      console.error("Failed to send message", err);
      setIsThinking(false);
      const errorMessage = err.response?.data?.error || err.message || 'Failed to reach the server.';
      setMessages(prev => [...prev, { role: 'system', content: `Error: ${errorMessage}` }]);
    }
  };

  const handleInput = (e) => {
    setInput(e.target.value);
    if (textareaRef.current) {
      textareaRef.current.style.height = 'auto';
      textareaRef.current.style.height = `${Math.min(textareaRef.current.scrollHeight, 120)}px`;
    }
  };

  return (
    <div className={styles.container}>
      <header className={styles.header}>
        <div>
          <h1>Shobhit GPT</h1>
          <p className={styles.subtitle}>Official AI Assistant</p>
        </div>
        <button onClick={handleLogout} className={styles.logoutBtn}>Logout</button>
      </header>
      
      <main className={styles.chatArea}>
        {messages.map((msg, index) => (
          <MessageBubble key={index} role={msg.role} content={msg.content} imageBase64={msg.imageBase64} />
        ))}
        {isThinking && <MessageBubble role="assistant" content="THINKING" />}
        <div ref={messagesEndRef} />
      </main>
      
      <footer className={styles.footer}>
        <form onSubmit={handleSend} className={styles.inputArea}>
          {imageBase64 && (
            <div className={styles.imagePreview}>
              <img src={imageBase64} alt="Upload preview" />
              <button type="button" onClick={() => setImageBase64(null)}>×</button>
            </div>
          )}
          <div className={styles.inputWrapper}>
            <ImageUpload onImageSelected={setImageBase64} />
            <textarea
              ref={textareaRef}
              value={input} 
              onChange={handleInput}
              onKeyDown={(e) => {
                if (e.key === 'Enter' && !e.shiftKey) {
                  e.preventDefault();
                  handleSend(e);
                }
              }}
              placeholder="Ask Shobhit GPT..."
              className={styles.textInput}
              disabled={isThinking || activeJobId !== null}
              rows={1}
            />
            <button type="submit" className={styles.sendBtn} disabled={isThinking || activeJobId !== null || (!input.trim() && !imageBase64)}>
              <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><line x1="22" y1="2" x2="11" y2="13"></line><polygon points="22 2 15 22 11 13 2 9 22 2"></polygon></svg>
            </button>
          </div>
        </form>
      </footer>
    </div>
  );
};

export default ChatPage;
