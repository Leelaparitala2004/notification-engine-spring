**# System Workflow Documentation**



**## 6-Stage Pipeline**



**### Stage 1: Expiry Check**

**- Checks expires\_at field**

**- If expired → "never"**



**### Stage 2: Deduplication**

**- Exact hash (SHA-256)**

**- Near hash (MD5)**

**- If duplicate → "never"**



**### Stage 3: Rule Engine**

**- Evaluates active rules**

**- Priority-based execution**

**- First match wins**



**### Stage 4: Fatigue Check**

**- Channel limits: push(20), sms(5), email(10), in\_app(50)**

**- Global limit: 30/hour**

**- Cooldowns: promo(6h), marketing(12h), reminder(15m)**



**### Stage 5: AI Scoring**

**- Groq LLaMA-3.3-70B**

**- 3 retry attempts**

**- Returns decision + confidence**



**### Stage 6: Fallback**

**- Critical events → "now"**

**- Promotional → "never"**

**- Default → "later"**

