export function RealtimeStatus({ live }: { live: boolean }) {
  return (
    <span role="status" className="inline-flex items-center gap-1.5 text-xs font-medium text-[#6d492f]">
      <span aria-hidden="true" className={`h-2 w-2 rounded-full ${live ? 'bg-emerald-600' : 'bg-amber-600'}`} />
      {live ? 'Đang cập nhật trực tiếp' : 'Đang đồng bộ định kỳ'}
    </span>
  );
}
