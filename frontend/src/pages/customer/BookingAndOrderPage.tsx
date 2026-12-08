import React, { useState, useEffect } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useAuthStore } from '../../store/useAuthStore';
import { useCartStore } from '../../store/useCartStore';
import { catalogApi, bookingApi, getOrderRequestError } from '../../api/client';
import { getUnavailableTableIds } from '../../api/reservationAvailability';
import { DiningTable, PaymentMethod, CreateOrderRequest } from '../../types';
import { getRestaurantDate, getTomorrowAtRestaurant, toReservationInstant } from '../../utils/reservationTime';
import { Calendar, Utensils, CheckCircle2, AlertCircle, ArrowRight, MapPin, Info } from 'lucide-react';

export const BookingAndOrderPage: React.FC = () => {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const queryTableId = searchParams.get('tableId');

  const { user } = useAuthStore();
  const { items, clearCart, getTotalAmount, tableId: preselectedTableId, setTable } = useCartStore();

  const [tables, setTables] = useState<DiningTable[]>([]);
  const [tableLoadState, setTableLoadState] = useState<'loading' | 'loaded' | 'failed'>('loading');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [tableNotice, setTableNotice] = useState<string | null>(null);

  // Dữ liệu trên biểu mẫu
  const [selectedTableId, setSelectedTableId] = useState<number>(() => {
    if (queryTableId) return Number(queryTableId);
    return preselectedTableId || 0;
  });
  const [date, setDate] = useState(() => searchParams.get('date') || getTomorrowAtRestaurant(new Date()));
  const [time, setTime] = useState(() => searchParams.get('time') || '18:30');
  const [partySize, setPartySize] = useState(4);
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('VNPAY');
  const [note, setNote] = useState('');

  // Thông tin liên hệ khách hàng
  const [customerName, setCustomerName] = useState(user?.fullName || '');
  const [customerEmail, setCustomerEmail] = useState(user?.email || '');
  const [customerPhone, setCustomerPhone] = useState(user?.phone || '');

  useEffect(() => {
    const controller = new AbortController();
    const fetchTables = async () => {
      const reservationTime = toReservationInstant(date, time);
      if (!reservationTime || reservationTime.getTime() < Date.now() - 5 * 60_000) {
        setTableLoadState('failed');
        setTableNotice('Vui lòng chọn ngày và giờ dùng bữa hợp lệ.');
        return;
      }
      setTableLoadState('loading');
      setTableNotice(null);
      try {
        const [response, unavailable] = await Promise.all([
          catalogApi.get<DiningTable[]>('/tables', { signal: controller.signal }),
          getUnavailableTableIds(reservationTime, controller.signal),
        ]);
        if (!Array.isArray(response.data)) throw new Error('Sơ đồ bàn không hợp lệ.');
        const tableList = response.data.map((table): DiningTable => ({
          ...table,
          status: unavailable.has(table.id) ? (table.status === 'OCCUPIED' ? 'OCCUPIED' : 'RESERVED') : 'AVAILABLE',
        }));
        setTables(tableList);
        setSelectedTableId((previous) => {
          const targetId = previous || Number(queryTableId) || preselectedTableId;
          const target = tableList.find((table) => table.id === targetId && table.status === 'AVAILABLE' && table.capacity >= partySize);
          return target?.id || tableList.find((table) => table.status === 'AVAILABLE' && table.capacity >= partySize)?.id || 0;
        });
        setTableLoadState('loaded');
      } catch (err) {
        if (controller.signal.aborted) return;
        setTableNotice(getOrderRequestError(err, 'Không thể tra cứu bàn vào giờ đã chọn.'));
        setTableLoadState('failed');
      }
    };
    fetchTables();
    return () => controller.abort();
  }, [date, time, partySize, queryTableId, preselectedTableId]);

  const selectedTable = tables.find((t) => t.id === selectedTableId);
  const totalFoodAmount = getTotalAmount();

  const handleSubmitOrder = async (e: React.FormEvent) => {
    e.preventDefault();
    if (tableLoadState !== 'loaded') return;

    if (!selectedTableId) {
      setError('Vui lòng chọn bàn ăn bạn muốn đặt.');
      return;
    }

    if (selectedTable && selectedTable.status !== 'AVAILABLE') {
      setError('Bàn bạn chọn hiện không còn trống. Vui lòng chọn bàn có trạng thái Trống.');
      return;
    }

    if (selectedTable && selectedTable.capacity < partySize) {
      setError(`Bàn ${selectedTable.tableNumber} chỉ có sức chứa tối đa ${selectedTable.capacity} người, không đủ cho đoàn ${partySize} khách. Vui lòng chọn bàn khác hoặc giảm số lượng khách.`);
      return;
    }

    const reservationDateTime = toReservationInstant(date, time);
    if (!reservationDateTime) {
      setError('Vui lòng chọn ngày và giờ dùng bữa hợp lệ.');
      return;
    }

    try {
      setSubmitting(true);
      setError(null);

      const orderPayload: CreateOrderRequest = {
        tableId: selectedTableId,
        reservationTime: reservationDateTime.toISOString(),
        partySize,
        customerName: customerName.trim(),
        customerEmail: customerEmail.trim(),
        customerPhone: customerPhone.trim(),
        note: note.trim() || undefined,
        paymentMethod,
        items: items.map((i) => ({
          menuItemId: i.menuItem.id,
          quantity: i.quantity,
          note: i.note,
        })),
      };

      const res = await bookingApi.post('/orders', orderPayload);
      const createdOrder = res.data;

      // Xóa giỏ hàng sau khi đặt thành công
      clearCart();

      // Chuyển sang trang lịch sử đơn hoặc trang thông báo
      navigate('/my-orders', {
        state: { newOrderCode: createdOrder.orderCode },
      });
    } catch (err) {
      setError(getOrderRequestError(err, 'Không thể hoàn tất đặt bàn.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="max-w-6xl mx-auto px-4 py-10">
      {/* Title */}
      <div className="mb-8">
        <h1 className="font-serif text-3xl sm:text-4xl font-extrabold text-[#462c1a]">
          Đặt Bàn Trước & Chọn Món
        </h1>
        <p className="text-sm text-[#7d6756] mt-2">
          Chọn vị trí không gian ấm cúng tại Bếp Việt, xác nhận thời gian dùng bữa và gọi trước những món ngon truyền thống.
        </p>
      </div>

      {error && (
        <div className="mb-6 flex items-start gap-3 p-4 bg-red-50 border border-red-200 rounded-2xl text-red-700 text-sm">
          <AlertCircle className="w-5 h-5 flex-shrink-0 mt-0.5" />
          <span>{error}</span>
        </div>
      )}

      {tableNotice && (
        <div className="mb-6 flex items-start gap-3 p-4 bg-amber-50 border border-amber-200 rounded-2xl text-amber-800 text-sm">
          <Info className="w-5 h-5 flex-shrink-0 mt-0.5 text-amber-600" />
          <span>{tableNotice}</span>
        </div>
      )}

      <form onSubmit={handleSubmitOrder} className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        {/* Cột 1 & 2: Thông tin thời gian & Chọn bàn */}
        <div className="lg:col-span-2 space-y-6">
          {/* Card 1: Thời gian & Số lượng khách */}
          <div className="bg-white p-6 sm:p-8 rounded-3xl border border-[#e8dbce] shadow-sm space-y-6">
            <h2 className="font-serif text-xl font-bold text-[#462c1a] flex items-center gap-2">
              <Calendar className="w-5 h-5 text-[#8B1E0F]" />
              <span>1. Thời Gian & Số Lượng Khách</span>
            </h2>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <div>
                <label htmlFor="reservation-date" className="block text-xs font-bold text-[#462c1a] uppercase tracking-wider mb-2">
                  Ngày Dùng Bữa *
                </label>
                <div className="relative">
                  <input
                    id="reservation-date"
                    type="date"
                    required
                    value={date}
                    min={getRestaurantDate(new Date())}
                    onChange={(e) => setDate(e.target.value)}
                    className="w-full px-4 py-3 bg-[#faf7f2] border border-[#d1c2b4] rounded-2xl text-sm focus:outline-none focus:ring-2 focus:ring-[#8B1E0F] text-[#462c1a]"
                  />
                </div>
              </div>

              <div>
                <label htmlFor="reservation-time" className="block text-xs font-bold text-[#462c1a] uppercase tracking-wider mb-2">
                  Giờ Dùng Bữa (giờ Việt Nam) *
                </label>
                <div className="relative">
                  <input
                    id="reservation-time"
                    type="time"
                    required
                    value={time}
                    onChange={(e) => setTime(e.target.value)}
                    className="w-full px-4 py-3 bg-[#faf7f2] border border-[#d1c2b4] rounded-2xl text-sm focus:outline-none focus:ring-2 focus:ring-[#8B1E0F] text-[#462c1a]"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold text-[#462c1a] uppercase tracking-wider mb-2">
                  Số Lượng Khách *
                </label>
                <div className="relative">
                  <input
                    type="number"
                    min="1"
                    max="30"
                    required
                    value={partySize}
                    onChange={(e) => setPartySize(parseInt(e.target.value) || 1)}
                    className="w-full px-4 py-3 bg-[#faf7f2] border border-[#d1c2b4] rounded-2xl text-sm focus:outline-none focus:ring-2 focus:ring-[#8B1E0F] text-[#462c1a]"
                  />
                </div>
              </div>
            </div>
          </div>

          {/* Card 2: Chọn bàn ăn */}
          <div className="bg-white p-6 sm:p-8 rounded-3xl border border-[#e8dbce] shadow-sm space-y-6">
            <div className="flex items-center justify-between">
              <h2 className="font-serif text-xl font-bold text-[#462c1a] flex items-center gap-2">
                <MapPin className="w-5 h-5 text-[#8B1E0F]" />
                <span>2. Chọn Vị Trí Bàn Ăn</span>
              </h2>
              {tableLoadState === 'loaded' && selectedTable && (
                <span className="text-xs font-bold px-3 py-1 bg-[#8B1E0F]/10 text-[#8B1E0F] rounded-full">
                  Đã chọn: Bàn {selectedTable.tableNumber} ({selectedTable.area})
                </span>
              )}
            </div>

            {tableLoadState === 'loading' ? (
              <div className="p-8 text-center text-sm text-[#7d6756]">Đang tải sơ đồ bàn...</div>
            ) : tableLoadState === 'failed' ? (
              <p role="alert" className="p-8 text-center text-sm text-red-700">
                Không tải được danh sách bàn. Vui lòng tải lại trang để thử lại.
              </p>
            ) : (
              <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                {tables.map((table) => {
                  const isSelected = selectedTableId === table.id;
                  const isAvailable = table.status === 'AVAILABLE';
                  const isCapacityExceeded = table.capacity < partySize;
                  const isSelectable = isAvailable && !isCapacityExceeded;

                  return (
                    <button
                      type="button"
                      key={table.id}
                      disabled={!isSelectable}
                      onClick={() => {
                        setSelectedTableId(table.id);
                        setTable(table.id, table.tableNumber);
                      }}
                      className={`p-4 rounded-2xl border text-left transition ${
                        !isSelectable
                          ? 'border-[#e8dbce]/50 bg-stone-100/70 text-stone-400 opacity-60 cursor-not-allowed'
                          : isSelected
                          ? 'border-[#8B1E0F] bg-[#FFF8F0] ring-2 ring-[#8B1E0F]/20'
                          : 'border-[#e8dbce] bg-[#faf7f2]/50 hover:bg-[#faf7f2]'
                      }`}
                      title={
                        !isAvailable
                          ? `Bàn đang ${table.status === 'OCCUPIED' ? 'có khách ngồi' : 'đã được đặt trước'}`
                          : isCapacityExceeded
                          ? `Sức chứa ${table.capacity} người, không đủ cho ${partySize} khách`
                          : `Bàn trống: ${table.tableNumber}`
                      }
                    >
                      <div className="flex items-center justify-between mb-1">
                        <span className={`font-bold text-sm ${isSelectable ? 'text-[#462c1a]' : 'text-stone-500'}`}>
                          Bàn {table.tableNumber}
                        </span>
                        {isSelected && <CheckCircle2 className="w-4 h-4 text-[#8B1E0F]" />}
                      </div>
                      <div className="flex items-center justify-between mt-1">
                        <p className="text-xs text-[#7d6756]">{table.area}</p>
                        <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full ${
                          !isAvailable
                            ? table.status === 'OCCUPIED'
                              ? 'bg-[#b84a28]/10 text-[#b84a28]'
                              : 'bg-[#c85a17]/10 text-[#c85a17]'
                            : isCapacityExceeded
                            ? 'bg-amber-100 text-amber-800'
                            : 'bg-[#2d5a27]/10 text-[#2d5a27]'
                        }`}>
                          {!isAvailable
                            ? table.status === 'OCCUPIED' ? 'Có khách' : 'Đã đặt'
                            : isCapacityExceeded
                            ? 'Quá tải'
                            : 'Trống'}
                        </span>
                      </div>
                      <p className="text-xs font-medium text-[#9c8675] mt-2">Sức chứa: {table.capacity} người</p>
                    </button>
                  );
                })}
              </div>
            )}
          </div>

          {/* Card 3: Thông tin người đặt & Ghi chú */}
          <div className="bg-white p-6 sm:p-8 rounded-3xl border border-[#e8dbce] shadow-sm space-y-6">
            <h2 className="font-serif text-xl font-bold text-[#462c1a]">
              3. Thông Tin Liên Hệ & Ghi Chú
            </h2>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <div>
                <label className="block text-xs font-bold text-[#462c1a] uppercase tracking-wider mb-2">
                  Tên Khách Hàng *
                </label>
                <input
                  type="text"
                  required
                  value={customerName}
                  onChange={(e) => setCustomerName(e.target.value)}
                  className="w-full px-4 py-2.5 bg-[#faf7f2] border border-[#d1c2b4] rounded-2xl text-sm text-[#462c1a]"
                />
              </div>

              <div>
                <label className="block text-xs font-bold text-[#462c1a] uppercase tracking-wider mb-2">
                  Email Nhận Xác Nhận *
                </label>
                <input
                  type="email"
                  required
                  value={customerEmail}
                  onChange={(e) => setCustomerEmail(e.target.value)}
                  className="w-full px-4 py-2.5 bg-[#faf7f2] border border-[#d1c2b4] rounded-2xl text-sm text-[#462c1a]"
                />
              </div>

              <div>
                <label className="block text-xs font-bold text-[#462c1a] uppercase tracking-wider mb-2">
                  Số Điện Thoại *
                </label>
                <input
                  type="tel"
                  required
                  value={customerPhone}
                  onChange={(e) => setCustomerPhone(e.target.value)}
                  className="w-full px-4 py-2.5 bg-[#faf7f2] border border-[#d1c2b4] rounded-2xl text-sm text-[#462c1a]"
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-bold text-[#462c1a] uppercase tracking-wider mb-2">
                Ghi Chú Cho Nhà Hàng
              </label>
              <textarea
                rows={2}
                value={note}
                onChange={(e) => setNote(e.target.value)}
                placeholder="vd: Bàn gần cửa sổ, có trẻ nhỏ, chuẩn bị ghế trẻ em..."
                className="w-full px-4 py-2.5 bg-[#faf7f2] border border-[#d1c2b4] rounded-2xl text-sm text-[#462c1a]"
              />
            </div>
          </div>
        </div>

        {/* Cột 3: Tóm tắt đơn hàng & Thanh toán */}
        <div className="space-y-6">
          <div className="bg-white p-6 sm:p-8 rounded-3xl border border-[#e8dbce] shadow-sm space-y-6 sticky top-24">
            <h2 className="font-serif text-xl font-bold text-[#462c1a] flex items-center gap-2">
              <Utensils className="w-5 h-5 text-[#8B1E0F]" />
              <span>Tóm Tắt Đặt Bàn</span>
            </h2>

            {/* Thông tin bàn */}
            <div className="p-4 rounded-2xl bg-[#faf7f2] border border-[#e8dbce] text-xs space-y-1.5 text-[#7d6756]">
              <p>
                <strong className="text-[#462c1a]">Vị trí bàn:</strong> {selectedTable?.tableNumber || 'Chưa chọn'} ({selectedTable?.area})
              </p>
              <p>
                <strong className="text-[#462c1a]">Thời gian:</strong> {time} ngày {date}
              </p>
              <p>
                <strong className="text-[#462c1a]">Số khách:</strong> {partySize} người
              </p>
            </div>

            {/* Danh sách món ăn */}
            <div className="space-y-2">
              <h3 className="text-xs font-bold uppercase tracking-wider text-[#9c8675]">
                Món Gọi Kèm ({items.length} món)
              </h3>
              {items.length === 0 ? (
                <p className="text-xs text-[#7d6756] italic">
                  Chưa có món nào. Bạn có thể đặt bàn trước và gọi món sau khi đến nhà hàng.
                </p>
              ) : (
                <div className="max-h-48 overflow-y-auto space-y-2 pr-1">
                  {items.map((i) => (
                    <div key={i.menuItem.id} className="flex justify-between items-center text-xs">
                      <span className="text-[#462c1a] truncate max-w-[150px]">
                        {i.menuItem.name} <span className="text-[#7d6756]">x{i.quantity}</span>
                      </span>
                      <span className="font-bold text-[#8B1E0F]">
                        {(i.menuItem.price * i.quantity).toLocaleString('vi-VN')} đ
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </div>

            {/* Phương thức thanh toán */}
            <div className="space-y-2 pt-2 border-t border-[#e8dbce]">
              <label className="block text-xs font-bold text-[#462c1a] uppercase tracking-wider">
                Phương Thức Thanh Toán
              </label>
              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={() => setPaymentMethod('VNPAY')}
                  className={`p-3 rounded-xl border text-xs font-bold transition text-center ${
                    paymentMethod === 'VNPAY'
                      ? 'border-[#8B1E0F] bg-[#8B1E0F] text-white'
                      : 'border-[#d1c2b4] text-[#462c1a] bg-[#faf7f2]'
                  }`}
                >
                  VNPAY Trực Tuyến
                </button>
                <button
                  type="button"
                  onClick={() => setPaymentMethod('CASH')}
                  className={`p-3 rounded-xl border text-xs font-bold transition text-center ${
                    paymentMethod === 'CASH'
                      ? 'border-[#8B1E0F] bg-[#8B1E0F] text-white'
                      : 'border-[#d1c2b4] text-[#462c1a] bg-[#faf7f2]'
                  }`}
                >
                  Tiền Mặt Tại Quầy
                </button>
              </div>
            </div>

            {/* Tổng tiền */}
            <div className="pt-4 border-t border-[#e8dbce] flex justify-between items-center">
              <span className="text-sm font-bold text-[#462c1a]">Tổng tiền dự kiến:</span>
              <span className="font-serif text-2xl font-black text-[#8B1E0F]">
                {totalFoodAmount.toLocaleString('vi-VN')} đ
              </span>
            </div>

            <button
              type="submit"
              disabled={submitting || tableLoadState !== 'loaded'}
              className="w-full flex items-center justify-center gap-2 py-4 px-6 rounded-2xl text-white font-bold text-sm bg-[#8B1E0F] hover:bg-[#70180B] active:scale-[0.99] transition shadow-lg disabled:opacity-50"
            >
              <span>{submitting ? 'Đang Xử Lý...' : 'Xác Nhận Đặt Bàn & Gửi Email'}</span>
              <ArrowRight className="w-4 h-4" />
            </button>
          </div>
        </div>
      </form>
    </div>
  );
};
