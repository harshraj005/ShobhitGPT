import React from 'react';
import styles from './MessageBubble.module.css';

const MessageBubble = ({ role, content, imageBase64 }) => {
  const isUser = role === 'user' || role === 'USER';
  const isSystem = role === 'system' || role === 'SYSTEM';
  const isThinking = content === 'THINKING';

  return (
    <div className={`${styles.wrapper} ${isUser ? styles.wrapperUser : isSystem ? styles.wrapperSystem : styles.wrapperAssistant}`}>
      <div className={`${styles.bubble} ${isUser ? styles.bubbleUser : isSystem ? styles.bubbleSystem : styles.bubbleAssistant}`}>
        {imageBase64 && (
          <img src={imageBase64} alt="Attached" className={styles.attachedImage} />
        )}
        
        {isThinking ? (
          <div className={styles.typingIndicator}>
            <span></span><span></span><span></span>
          </div>
        ) : (
          <div className={styles.content}>{content}</div>
        )}
      </div>
    </div>
  );
};

export default MessageBubble;
