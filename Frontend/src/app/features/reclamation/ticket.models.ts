export type TicketStatus = 'OPEN' | 'IN_PROGRESS' | 'CLOSED';

export interface TicketMessage {
  id: number;
  sender: 'CLIENT' | 'AGENCY';
  content: string;
}

export interface Ticket {
  id: number;
  userId: string;
  bookingId: number;
  subject: string;
  status: TicketStatus;
  messages: TicketMessage[];
}

export interface TicketRequest {
  bookingId: number;
  subject: string;
  content: string;
}
