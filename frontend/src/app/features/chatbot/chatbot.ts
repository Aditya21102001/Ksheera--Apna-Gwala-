import { Component, ChangeDetectionStrategy, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { AiService, ChatTurn } from '../../core/ai.service';

@Component({
  selector: 'app-chatbot',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule],
  template: `
    @if (open()) {
      <div class="panel card">
        <div class="row head">
          <strong>🐄 Ksheera Assistant</strong>
          <span class="spacer"></span>
          <button class="ghost" (click)="open.set(false)">✕</button>
        </div>
        <div class="log">
          @for (m of messages(); track $index) {
            <div class="msg" [class.me]="m.role === 'user'">{{ m.content }}</div>
          }
          @if (thinking()) { <div class="msg">…</div> }
        </div>
        <div class="row">
          <input [(ngModel)]="draft" placeholder="Ask about products, orders…"
                 (keyup.enter)="send()" />
          <button (click)="send()" [disabled]="thinking()">Send</button>
        </div>
      </div>
    } @else {
      <button class="fab" (click)="open.set(true)" title="Chat with us">💬</button>
    }
  `,
  styles: [`
    .fab { position: fixed; bottom: 20px; right: 20px; width: 56px; height: 56px; border-radius: 50%; font-size: 1.5rem; box-shadow: var(--shadow); z-index: 200; }
    .panel { position: fixed; bottom: 20px; right: 20px; width: min(360px, 92vw); height: 460px; display: flex; flex-direction: column; gap: 0.5rem; z-index: 200; }
    .head { border-bottom: 1px solid var(--border); padding-bottom: 0.4rem; }
    .log { flex: 1; overflow-y: auto; display: flex; flex-direction: column; gap: 0.4rem; }
    .msg { background: var(--brand-light); padding: 0.5rem 0.7rem; border-radius: 10px; max-width: 85%; align-self: flex-start; font-size: 0.9rem; }
    .msg.me { background: var(--brand); color: #fff; align-self: flex-end; }
  `],
})
export class Chatbot {
  private ai = inject(AiService);
  open = signal(false);
  draft = '';
  thinking = signal(false);
  messages = signal<ChatTurn[]>([
    { role: 'assistant', content: 'Hi! I can help with products, orders, delivery and more. How can I help?' },
  ]);

  async send(): Promise<void> {
    const text = this.draft.trim();
    if (!text || this.thinking()) return;
    this.draft = '';
    const history = this.messages();
    this.messages.set([...history, { role: 'user', content: text }]);
    this.thinking.set(true);
    try {
      const res = await firstValueFrom(this.ai.chat(text, history));
      this.messages.update((m) => [...m, { role: 'assistant', content: res.reply }]);
    } catch {
      this.messages.update((m) => [
        ...m,
        { role: 'assistant', content: 'Sorry, I could not reach the assistant right now.' },
      ]);
    } finally {
      this.thinking.set(false);
    }
  }
}
