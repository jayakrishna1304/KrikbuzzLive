
import {
  useCallback,
  useEffect,
  useRef,
  useState,
} from 'react';

import type { FormEvent } from 'react';

import { api } from '../lib/api';
import { EP } from '../config';
import { useApp } from '../app-context';

import type { ChatMsg, Row } from '../types';

// ============================================
// CHAT
// ============================================

export function Chat({
  id,
  cycleNumber,
  messages,
}: {
  id: string;
  cycleNumber?: number;
  messages: ChatMsg[];
}) {
  const { toast } = useApp();

  const [text, setText] = useState('');
  const [sending, setSending] = useState(false);
  const [shake, setShake] = useState(false);

  const messagesEndRef = useRef<HTMLDivElement>(null);
  const messagesBoxRef = useRef<HTMLDivElement>(null);
  const shouldAutoScroll = useRef(true);

  // Clear unsent text when a new match cycle starts.
  useEffect(() => {
    setText('');
    setShake(false);
  }, [cycleNumber]);

  useEffect(() => {
    const box = messagesBoxRef.current;

    if (!box || !shouldAutoScroll.current) return;

    messagesEndRef.current?.scrollIntoView({
      behavior: 'smooth',
      block: 'end',
    });
  }, [messages.length]);

  const send = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    const message = text.trim();

    if (!message || sending) return;

    if (cycleNumber == null) {
      toast('Match cycle is not available yet.');
      return;
    }

    setSending(true);

    try {
      const params = new URLSearchParams({
        cycleNumber: String(cycleNumber),
      });

      await api(
        `${EP.chat(id)}?${params.toString()}`,
        { text: message }
      );

      setText('');
      shouldAutoScroll.current = true;
    } catch (err: unknown) {
      setShake(true);

      const error = err as {
        status?: number;
        message?: string;
      };

      if (error.status === 422) {
        toast(
          'Message blocked by moderation. Keep it respectful.'
        );
      } else if (error.status === 429) {
        toast(
          'Too fast. Maximum 5 messages per 10 seconds.'
        );
      } else {
        toast(error.message ?? 'Unable to send message.');
      }
    } finally {
      setSending(false);
    }
  };

  const handleScroll = () => {
    const box = messagesBoxRef.current;

    if (!box) return;

    const distanceFromBottom =
      box.scrollHeight -
      box.scrollTop -
      box.clientHeight;

    shouldAutoScroll.current = distanceFromBottom < 90;
  };

  const formatTime = (value?: string) => {
    if (!value) return '';

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) return '';

    return date.toLocaleTimeString([], {
      hour: '2-digit',
      minute: '2-digit',
    });
  };

  return (
    <section className="panel chat-panel">
      <div className="social-heading">
        <div>
          <span className="eyebrow">FAN COMMUNITY</span>
          <h2>Live chat</h2>
          <p>Share the excitement with other fans.</p>
        </div>

        <span className="chat-live-indicator">
          <i />
          LIVE
        </span>
      </div>

      <div
        ref={messagesBoxRef}
        className="msgs chat-messages"
        aria-live="polite"
        aria-relevant="additions"
        aria-label="Live fan chat"
        onScroll={handleScroll}
      >
        {messages.length ? (
          messages.map((message, index) => (
            <article
              className="chat-message"
              key={
                message.id ??
                `${message.createdAt ?? 'message'}-${index}`
              }
            >
              <div className="chat-avatar" aria-hidden="true">
                {(message.name ?? message.user?.name ?? 'F')
                  .trim()
                  .charAt(0)
                  .toUpperCase()}
              </div>

              <div className="chat-message-body">
                <div className="chat-message-meta">
                  <strong>
                    {message.name ??
                      message.user?.name ??
                      'Fan'}
                  </strong>

                  {message.createdAt && (
                    <time dateTime={message.createdAt}>
                      {formatTime(message.createdAt)}
                    </time>
                  )}
                </div>

                <p>{message.text}</p>
              </div>
            </article>
          ))
        ) : (
          <div className="chat-empty">
            <span>💬</span>
            <strong>No messages yet</strong>
            <p>Be the first to talk about the match.</p>
          </div>
        )}

        <div ref={messagesEndRef} />
      </div>

      <form
        className={`chat-compose ${shake ? 'shake' : ''}`}
        onAnimationEnd={() => setShake(false)}
        onSubmit={send}
      >
        <input
          aria-label="Chat message"
          placeholder="Write a message..."
          value={text}
          maxLength={200}
          disabled={sending || cycleNumber == null}
          onChange={event => setText(event.target.value)}
        />

        <button
          type="submit"
          disabled={
            sending ||
            !text.trim() ||
            cycleNumber == null
          }
        >
          {sending ? 'Sending...' : 'Send'}
        </button>
      </form>

      <div className="chat-footer">
        <small>{text.length}/200 characters</small>
        <small>
          Be respectful · Messages are moderated
        </small>
      </div>
    </section>
  );
}

// ============================================
// LEADERBOARD
// ============================================

export function Leaderboard({
  id,
  over,
}: {
  id: string;
  over?: number;
}) {
  const [rows, setRows] = useState<Row[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadLeaderboard = useCallback(async () => {
    try {
      const data = await api<any>(EP.leaderboard(id));

      const result = Array.isArray(data)
        ? data
        : data.leaderboard ?? [];

      setRows(result);
      setError('');
    } catch (err: unknown) {
      const error = err as { message?: string };

      setError(
        error.message ?? 'Unable to load leaderboard'
      );
    } finally {
      setLoading(false);
    }
  }, [id]);

  useEffect(() => {
    let active = true;
    let requestInProgress = false;

    const refresh = async () => {
      if (!active || requestInProgress) return;

      requestInProgress = true;

      try {
        await loadLeaderboard();
      } finally {
        requestInProgress = false;
      }
    };

    void refresh();

    const interval = window.setInterval(() => {
      void refresh();
    }, 5000);

    return () => {
      active = false;
      window.clearInterval(interval);
    };
  }, [loadLeaderboard, over]);

  if (loading) {
    return (
      <section className="panel leaderboard-panel">
        <div className="social-loading">
          Loading leaderboard...
        </div>
      </section>
    );
  }

  if (error) {
    return (
      <section
        className="panel leaderboard-panel"
        role="alert"
      >
        <p>{error}</p>

        <button
          type="button"
          onClick={() => {
            setLoading(true);
            void loadLeaderboard();
          }}
        >
          Retry
        </button>
      </section>
    );
  }

  return (
    <section className="panel leaderboard-panel">
      <div className="social-heading">
        <div>
          <span className="eyebrow">FAN RANKINGS</span>
          <h2>Prediction leaderboard</h2>
          <p>Earn points with accurate predictions.</p>
        </div>

        <span className="leaderboard-live">
          LIVE RANKINGS
        </span>
      </div>

      {rows.length === 0 ? (
        <div className="chat-empty">
          <span>🏆</span>
          <strong>No points yet</strong>
          <p>Make a prediction to join the leaderboard.</p>
        </div>
      ) : (
        <ol className="leaderboard-list">
          {rows.map((row, index) => (
            <li
              key={`${row.userId ?? row.name}-${index}`}
              className={
                index === 0 ? 'leaderboard-first' : ''
              }
            >
              <span className="leaderboard-rank">
                {index === 0 ? '👑' : index + 1}
              </span>

              <span className="leaderboard-avatar">
                {(row.name ?? 'F')
                  .charAt(0)
                  .toUpperCase()}
              </span>

              <span className="leaderboard-name">
                {row.name}
              </span>

              <strong className="leaderboard-points">
                {row.points} <small>PTS</small>
              </strong>
            </li>
          ))}
        </ol>
      )}
    </section>
  );
}

// ============================================
// ASK THE MATCH
// ============================================

type SpeechRecognitionResult = {
  transcript: string;
};

type SpeechRecognitionEvent = {
  results: ArrayLike<ArrayLike<SpeechRecognitionResult>>;
};

type SpeechRecognitionInstance = {
  lang: string;
  interimResults?: boolean;
  onresult: ((event: SpeechRecognitionEvent) => void) | null;
  onerror: (() => void) | null;
  onend: (() => void) | null;
  start: () => void;
  stop: () => void;
  abort?: () => void;
};

type SpeechRecognitionConstructor =
  new () => SpeechRecognitionInstance;

export function Ask({ id }: { id: string }) {
  const [question, setQuestion] = useState('');
  const [answer, setAnswer] = useState('');
  const [loading, setLoading] = useState(false);
  const [listening, setListening] = useState(false);

  const recognitionRef =
    useRef<SpeechRecognitionInstance | null>(null);

  const run = async (value: string) => {
    const cleanQuestion = value.trim();

    if (!cleanQuestion || loading) return;

    setLoading(true);
    setAnswer('Checking the match data...');

    try {
      const data = await api<{ answer: string }>(
        EP.ask(id),
        { question: cleanQuestion }
      );

      setAnswer(
        data.answer ?? 'No answer was returned.'
      );
    } catch (err: unknown) {
      const error = err as { message?: string };

      setAnswer(
        error.message ??
        'Unable to answer this question right now.'
      );
    } finally {
      setLoading(false);
    }
  };

  const ask = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    void run(question);
  };

  const listen = () => {
    if (listening) {
      recognitionRef.current?.stop();
      return;
    }

    const browserWindow = window as typeof window & {
      SpeechRecognition?: SpeechRecognitionConstructor;
      webkitSpeechRecognition?: SpeechRecognitionConstructor;
    };

    const Recognition =
      browserWindow.SpeechRecognition ??
      browserWindow.webkitSpeechRecognition;

    if (!Recognition) {
      setAnswer(
        'Voice recognition is not supported in this browser. Please type your question.'
      );
      return;
    }

    try {
      const recognition = new Recognition();

      recognition.lang = 'en-IN';
      recognition.interimResults = false;

      recognition.onresult = event => {
        const transcript =
          event.results[0]?.[0]?.transcript?.trim();

        if (!transcript) return;

        setQuestion(transcript);
        void run(transcript);
      };

      recognition.onerror = () => {
        setAnswer(
          'Could not hear you. Allow microphone access or type your question.'
        );

        setListening(false);
      };

      recognition.onend = () => {
        setListening(false);
      };

      recognitionRef.current = recognition;

      setListening(true);
      recognition.start();
    } catch {
      setListening(false);

      setAnswer(
        'Unable to start voice recognition. Please type your question.'
      );
    }
  };

  useEffect(() => {
    return () => {
      recognitionRef.current?.abort?.();
      recognitionRef.current = null;
    };
  }, []);

  return (
    <section className="panel ask-panel">
      <div className="social-heading">
        <div>
          <span className="eyebrow">
            AI MATCH ASSISTANT
          </span>

          <h2>Ask the match</h2>

          <p>
            Ask questions about the match and its recorded statistics.
          </p>
        </div>

        <span className="ask-ai-icon">✦</span>
      </div>

      <form className="ask-compose" onSubmit={ask}>
        <input
          aria-label="Question about the match"
          placeholder="Who is the top scorer?"
          value={question}
          maxLength={300}
          required
          disabled={loading}
          onChange={event =>
            setQuestion(event.target.value)
          }
        />

        <button
          type="submit"
          disabled={loading || !question.trim()}
        >
          {loading ? 'Thinking...' : 'Ask'}
        </button>

        <button
          type="button"
          className={`ask-mic ${
            listening ? 'listening' : ''
          }`}
          aria-label={
            listening ? 'Stop voice input' : 'Ask by voice'
          }
          aria-pressed={listening}
          disabled={loading}
          onClick={listen}
        >
          {listening ? '■' : '🎤'}
        </button>
      </form>

      {listening && (
        <p className="ask-listening">
          <span className="prediction-pulse" />
          Listening... Speak your question.
        </p>
      )}

      {answer && (
        <div
          className="ask-answer"
          aria-live="polite"
          aria-busy={loading}
        >
          <div className="ask-answer-label">
            <span>✦</span>
            <strong>Match assistant</strong>
          </div>

          <p>{answer}</p>
        </div>
      )}
    </section>
  );
}
